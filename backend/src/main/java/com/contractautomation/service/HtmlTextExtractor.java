package com.contractautomation.service;

import java.util.Locale;
import java.util.regex.Pattern;

public final class HtmlTextExtractor {
    private static final Pattern SCRIPT = Pattern.compile("(?is)<script[^>]*>.*?</script>");
    private static final Pattern STYLE = Pattern.compile("(?is)<style[^>]*>.*?</style>");
    private static final Pattern TAG = Pattern.compile("(?is)<[^>]+>");
    private static final Pattern MULTI_NEWLINES = Pattern.compile("\n{3,}");
    private static final Pattern WHITESPACE = Pattern.compile("[\t\f\r ]+");

    private HtmlTextExtractor() {
    }

    public static String toText(String contentType, String body) {
        if (body == null) return "";

        String ct = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT);
        if (!ct.contains("html") && !ct.contains("xml") && !looksLikeHtml(body)) {
            return body;
        }

        String s = body;
        s = SCRIPT.matcher(s).replaceAll(" ");
        s = STYLE.matcher(s).replaceAll(" ");
        s = s.replaceAll("(?is)<br\\s*/?>", "\n");
        s = s.replaceAll("(?is)</(p|div|tr|li|h1|h2|h3|h4|h5|h6)>", "\n");
        s = TAG.matcher(s).replaceAll(" ");
        s = decodeEntities(s);
        s = s.replace("\u00A0", " ");
        s = WHITESPACE.matcher(s).replaceAll(" ");
        s = s.replaceAll(" *\n *", "\n");
        s = MULTI_NEWLINES.matcher(s).replaceAll("\n\n");
        return s.trim();
    }

    private static boolean looksLikeHtml(String s) {
        String lower = s.toLowerCase(Locale.ROOT);
        return lower.contains("<html") || lower.contains("<!doctype") || lower.contains("<body") || lower.contains("<document>");
    }

    private static String decodeEntities(String s) {
        String out = s;
        out = out.replace("&nbsp;", " ");
        out = out.replace("&amp;", "&");
        out = out.replace("&lt;", "<");
        out = out.replace("&gt;", ">");
        out = out.replace("&quot;", "\"");
        out = out.replace("&#160;", " ");
        out = out.replace("&#39;", "'");
        return out;
    }
}
