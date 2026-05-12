package com.contractautomation.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RemoteDocumentFetchService {
    private static final int[] ALLOWED_PORTS = new int[]{80, 443};

    private final HttpClient httpClient;
    private final long maxBytes;
    private final Duration requestTimeout;
    private final int maxRedirects;
    private final String defaultUserAgent;
    private final List<String> allowedHosts;

    public RemoteDocumentFetchService(
            @Value("${app.fetch.max-bytes:2000000}") long maxBytes,
            @Value("${app.fetch.timeout-seconds:20}") long timeoutSeconds,
            @Value("${app.fetch.max-redirects:5}") int maxRedirects,
            @Value("${app.fetch.user-agent:smart-contract-automation/1.0}") String defaultUserAgent,
            @Value("${app.fetch.allowed-hosts:}") String allowedHosts
    ) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(Math.max(timeoutSeconds, 1), 60)))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        this.maxBytes = Math.max(maxBytes, 1);
        this.requestTimeout = Duration.ofSeconds(Math.min(Math.max(timeoutSeconds, 1), 60));
        this.maxRedirects = Math.min(Math.max(maxRedirects, 0), 10);
        this.defaultUserAgent = defaultUserAgent == null || defaultUserAgent.isBlank()
                ? "smart-contract-automation/1.0"
                : defaultUserAgent;
        this.allowedHosts = Arrays.stream(allowedHosts.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(String::toLowerCase)
                .collect(Collectors.toList());
    }

    public FetchedDocument fetch(String url) throws FetchException {
        return fetch(url, null);
    }

    public FetchedDocument fetch(String url, String userAgentOverride) throws FetchException {
        URI uri = parseAndValidateUrl(url);
        String userAgent = (userAgentOverride == null || userAgentOverride.isBlank())
                ? defaultUserAgent
                : userAgentOverride.trim();
        if (isSecHost(uri)) {
            userAgent = ensureSecUserAgent(userAgent);
        }
        if (userAgent.length() > 256) {
            throw new FetchException("User-Agent too long");
        }
        return fetchWithRedirects(uri, 0, userAgent);
    }

    private FetchedDocument fetchWithRedirects(URI uri, int redirectCount, String userAgent) throws FetchException {
        if (redirectCount > maxRedirects) {
            throw new FetchException("Too many redirects");
        }

        validateDestination(uri);

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri)
                .timeout(requestTimeout)
                .GET()
                .header("Accept", "text/plain, text/html, application/xhtml+xml, application/xml;q=0.9, */*;q=0.8")
                .header("User-Agent", userAgent);

        HttpRequest request = requestBuilder.build();
        HttpResponse<InputStream> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (IOException e) {
            throw new FetchException("Failed to fetch URL: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FetchException("Fetch interrupted");
        }

        int status = response.statusCode();
        if (isRedirect(status)) {
            Optional<String> location = response.headers().firstValue("location");
            if (location.isEmpty()) {
                throw new FetchException("Redirect without Location header");
            }
            URI next = uri.resolve(location.get());
            return fetchWithRedirects(next, redirectCount + 1, userAgent);
        }

        if (status == 403 && isSecHost(uri) && !isDataSecHost(uri)) {
            URI fallback = withSecDataHost(uri);
            return fetchWithRedirects(fallback, redirectCount + 1, userAgent);
        }

        if (status < 200 || status >= 300) {
            throw new FetchException("Remote server returned HTTP " + status);
        }

        String contentType = response.headers().firstValue("content-type").orElse(null);
        if (contentType != null && !isAllowedContentType(contentType)) {
            throw new FetchException("Unsupported content type: " + contentType);
        }

        byte[] bytes;
        try (InputStream body = response.body()) {
            bytes = readUpToLimit(body, maxBytes);
        } catch (IOException e) {
            throw new FetchException("Failed to read response: " + e.getMessage());
        }

        Charset charset = extractCharset(contentType).orElse(StandardCharsets.UTF_8);
        String content;
        try {
            content = new String(bytes, charset);
        } catch (Exception e) {
            content = new String(bytes, StandardCharsets.UTF_8);
        }

        return new FetchedDocument(uri.toString(), contentType, content);
    }

    private static boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }

    private static boolean isAllowedContentType(String contentTypeHeader) {
        String lower = contentTypeHeader.toLowerCase(Locale.ROOT);
        if (lower.startsWith("text/")) return true;
        if (lower.startsWith("application/xhtml+xml")) return true;
        if (lower.startsWith("application/xml")) return true;
        if (lower.startsWith("application/json")) return true;
        return false;
    }

    private static Optional<Charset> extractCharset(String contentTypeHeader) {
        if (contentTypeHeader == null) return Optional.empty();
        String[] parts = contentTypeHeader.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.toLowerCase(Locale.ROOT).startsWith("charset=")) {
                String cs = trimmed.substring("charset=".length()).trim();
                try {
                    return Optional.of(Charset.forName(cs));
                } catch (Exception ignored) {
                    return Optional.empty();
                }
            }
        }
        return Optional.empty();
    }

    private static byte[] readUpToLimit(InputStream in, long maxBytes) throws IOException, FetchException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new FetchException("Remote content exceeds size limit");
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private URI parseAndValidateUrl(String url) throws FetchException {
        if (url == null || url.trim().isEmpty()) {
            throw new FetchException("URL cannot be blank");
        }
        URI uri;
        try {
            uri = new URI(url.trim());
        } catch (URISyntaxException e) {
            throw new FetchException("Invalid URL");
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new FetchException("URL scheme is required");
        }
        String lowerScheme = scheme.toLowerCase(Locale.ROOT);
        if (!lowerScheme.equals("http") && !lowerScheme.equals("https")) {
            throw new FetchException("Only http/https URLs are allowed");
        }

        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new FetchException("URL host is required");
        }

        if (!isHostAllowed(uri.getHost())) {
            throw new FetchException("Host not allowed");
        }
        return uri;
    }

    private static boolean isSecHost(URI uri) {
        String host = uri.getHost();
        if (host == null) return false;
        String lower = host.toLowerCase(Locale.ROOT);
        return lower.equals("sec.gov") || lower.endsWith(".sec.gov");
    }

    private static boolean isDataSecHost(URI uri) {
        String host = uri.getHost();
        if (host == null) return false;
        return host.equalsIgnoreCase("data.sec.gov");
    }

    private static URI withSecDataHost(URI uri) throws FetchException {
        try {
            return new URI(
                    uri.getScheme(),
                    uri.getUserInfo(),
                    "data.sec.gov",
                    uri.getPort(),
                    uri.getPath(),
                    uri.getQuery(),
                    uri.getFragment()
            );
        } catch (URISyntaxException e) {
            throw new FetchException("Invalid SEC fallback URL");
        }
    }

    private static String ensureSecUserAgent(String userAgent) {
        String ua = userAgent == null ? "" : userAgent.trim();
        if (ua.isBlank()) {
            return "smart-contract-automation/1.0 (contact: dev@example.com)";
        }
        String lower = ua.toLowerCase(Locale.ROOT);
        if (lower.contains("contact:")) {
            return ua;
        }
        String appended = ua + " (contact: dev@example.com)";
        return appended.length() > 256 ? ua : appended;
    }

    private void validateDestination(URI uri) throws FetchException {
        if (!isHostAllowed(uri.getHost())) {
            throw new FetchException("Host not allowed");
        }
        int port = uri.getPort();
        if (port != -1 && port != ALLOWED_PORTS[0] && port != ALLOWED_PORTS[1]) {
            throw new FetchException("Only ports 80 and 443 are allowed");
        }

        String host = uri.getHost();
        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (lowerHost.equals("localhost") || lowerHost.endsWith(".localhost") || lowerHost.endsWith(".local")) {
            throw new FetchException("Blocked host");
        }

        InetAddress[] resolved;
        try {
            resolved = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new FetchException("Unknown host");
        }

        for (InetAddress address : resolved) {
            if (isDisallowedAddress(address)) {
                throw new FetchException("Blocked destination");
            }
        }
    }

    private static boolean isDisallowedAddress(InetAddress address) {
        if (address.isAnyLocalAddress()) return true;
        if (address.isLoopbackAddress()) return true;
        if (address.isLinkLocalAddress()) return true;
        if (address.isSiteLocalAddress()) return true;
        if (address.isMulticastAddress()) return true;

        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            int ip = ((bytes[0] & 0xFF) << 24)
                    | ((bytes[1] & 0xFF) << 16)
                    | ((bytes[2] & 0xFF) << 8)
                    | (bytes[3] & 0xFF);

            if (inCidr(ip, 0x00000000, 8)) return true;
            if (inCidr(ip, 0x0A000000, 8)) return true;
            if (inCidr(ip, 0x7F000000, 8)) return true;
            if (inCidr(ip, 0xA9FE0000, 16)) return true;
            if (inCidr(ip, 0xAC100000, 12)) return true;
            if (inCidr(ip, 0xC0A80000, 16)) return true;
            if (inCidr(ip, 0x64400000, 10)) return true;
            if (inCidr(ip, 0xC0000000, 24)) return true;
            if (inCidr(ip, 0xC6120000, 15)) return true;
            if (inCidr(ip, 0xE0000000, 4)) return true;
            if (inCidr(ip, 0xF0000000, 4)) return true;
        }

        if (bytes.length == 16) {
            int first = bytes[0] & 0xFF;
            int second = bytes[1] & 0xFF;
            if ((first & 0xFE) == 0xFC) return true;
            if (first == 0xFE && (second & 0xC0) == 0x80) return true;
        }

        return false;
    }

    private static boolean inCidr(int ip, int base, int maskBits) {
        int mask = maskBits == 0 ? 0 : (int) (0xFFFFFFFFL << (32 - maskBits));
        return (ip & mask) == (base & mask);
    }

    private boolean isHostAllowed(String host) {
        if (host == null || host.isBlank()) return false;
        if (allowedHosts.isEmpty()) return true;
        String lower = host.toLowerCase(Locale.ROOT);
        for (String allowed : allowedHosts) {
            if (allowed.startsWith(".")) {
                String suffix = allowed.substring(1);
                if (lower.equals(suffix) || lower.endsWith("." + suffix)) {
                    return true;
                }
            } else {
                if (lower.equals(allowed) || lower.endsWith("." + allowed)) {
                    return true;
                }
            }
        }
        return false;
    }

    public record FetchedDocument(String url, String contentType, String content) {
    }

    public static class FetchException extends Exception {
        public FetchException(String message) {
            super(message);
        }
    }
}
