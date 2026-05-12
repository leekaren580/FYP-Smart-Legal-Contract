package com.contractautomation.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class FilingToDslService {
    private static final Pattern URL_CIK = Pattern.compile("/data/(\\d{4,12})/");
    private static final Pattern URL_ACCESSION = Pattern.compile("/(\\d{18})(?:\\.|/|$)");
    private static final Pattern ADDRESS_PATTERN = Pattern.compile("^0x[a-fA-F0-9]{40}$");

    private static final Pattern TYPE_TAG = Pattern.compile("(?im)^\\s*<TYPE>\\s*([^\\s<]+)\\s*$");
    private static final Pattern COMPANY_CONFORMED = Pattern.compile("(?im)^\\s*(?:COMPANY\\s+CONFORMED\\s+NAME|CONFORMED\\s+NAME)\\s*:\\s*(.+?)\\s*$");
    private static final Pattern EXACT_NAME = Pattern.compile("(?is)Exact\\s+name\\s+of\\s+registrant[^\n]*\n\n?\\s*([^\n]{2,200})");
    private static final Pattern DATE_OF_REPORT = Pattern.compile("(?is)Date\\s+of\\s+Report[^\n]*\n\n?\\s*([^\n]{4,80})");
    private static final Pattern TITLE_TAG = Pattern.compile("(?is)<title>\\s*(.{0,200}?)\\s*</title>");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\b(20\\d{2}-\\d{2}-\\d{2}|\\w+\\s+\\d{1,2},\\s+\\d{4}|\\d{1,2}/\\d{1,2}/\\d{2,4}|\\d{1,2}(?:st|nd|rd|th)?\\s+day\\s+of\\s+\\w+\\s*,?\\s+\\d{4})\\b");
    private static final Pattern LOAN_AMOUNT = Pattern.compile("(?is)\\b(?:loan amount|principal loan amount|value of loan|principal amount|amount of the loan|principal sum|amount borrowed|sum of)\\b[\\s\\S]{0,120}?((?:JPY|USD|EUR|GBP|US\\$|\\$|€|£)\\s?\\d{1,3}(?:,\\d{3})*(?:\\.\\d{2})?|\\d{1,3}(?:,\\d{3})*(?:\\.\\d{2})?\\s*(?:JPY|USD|EUR|GBP|US\\$|dollars|yen))");
    private static final Pattern LOAN_AMOUNT_ANY = Pattern.compile("(?i)\\b(?:JPY|USD|EUR|GBP|US\\$|\\$|€|£)\\s?\\d{1,3}(?:,\\d{3})+(?:\\.\\d{2})?\\b");
    private static final Pattern INTEREST_RATE = Pattern.compile("(?i)\\binterest\\s*rate\\b[^\\d]{0,60}(\\d{1,2}(?:\\.\\d{1,3})?\\s*%?)");
    private static final Pattern INTEREST_RATE_ALT = Pattern.compile("(?i)\\brate\\s+of\\s+(\\d{1,2}(?:\\.\\d{1,3})?)\\s*(?:percent|%)");
    private static final Pattern LOAN_START_DATE = Pattern.compile("(?i)\\b(effective date|date of this agreement|commencement date|loan date|date)\\b[^\\n]{0,60}(" + DATE_PATTERN + ")");
    private static final Pattern LOAN_MATURITY_DATE = Pattern.compile("(?i)\\b(maturity date|due date|repayment date)\\b[^\\n]{0,60}(" + DATE_PATTERN + ")");
    private static final Pattern LOAN_PAYMENT_SCHEDULE = Pattern.compile("(?i)\\b(monthly|quarterly|annually|weekly|semi-annually|semiannual|biweekly|daily)\\b");
    private static final Pattern LOAN_PARTY = Pattern.compile("(?im)^\\s*(Lender|Borrower)\\s*[:\\-]\\s*(.{2,120})$");
    private static final Pattern LOAN_PARTY_INLINE = Pattern.compile("(?is)(?:Between|And)\\s+([^\\n\\(]{2,200}?)\\s*\\((?:Hereinafter\\s+(?:referred\\s+to\\s+as|known\\s+as)\\s+)?[\"'“”]?\\s*(Borrower|Lender)\\s*[\"'“”]?\\s*\\)");
    private static final Pattern LOAN_PARTY_HEREINAFTER = Pattern.compile("(?is)\\b([^\\n\\(]{2,200}?)\\s*\\(\\s*Hereinafter\\s+(?:referred\\s+to\\s+as|known\\s+as)\\s+[\"'“”]?\\s*(Borrower|Lender)\\s*[\"'“”]?\\s*\\)");
    private static final Pattern LOAN_PARTY_AMONG = Pattern.compile("(?is)by\\s+and\\s+among\\s+([^\\n\\(]{2,200}?)\\s*\\([^\\)]*?\\bLENDER\\b[^\\)]*\\)\\s*(?:and|,)\\s+([^\\n\\(]{2,200}?)\\s*\\([^\\)]*?\\bBORROWER\\b[^\\)]*\\)");
    private static final Pattern LOAN_LUMP_SUM = Pattern.compile("(?i)\\b(lump sum|single payment)\\b");
    private static final Pattern LOAN_TERM = Pattern.compile("(?i)\\b(\\d{1,2}|one|two|three|four|five|six|seven|eight|nine|ten)\\s+year");
    private static final Pattern LOAN_DATE_LABEL = Pattern.compile("(?i)\\bDATE\\s*[:\\-]\\s*(" + DATE_PATTERN + ")");
    private static final Pattern LOAN_REPAYMENT_TERMS = Pattern.compile("(?i)payment period of this loan[^.]{0,200}");
    private static final Pattern LOAN_SCHEDULE_BLOCK = Pattern.compile("(?is)payment\\(s\\)[\\s\\S]{0,120}?schedule\\s*:\\s*([\\s\\S]{0,600})");
    private static final Pattern LOAN_MADE_DATE = Pattern.compile("(?i)made\\s+this\\s+(" + DATE_PATTERN + ")");
    private static final Pattern CONSULTING_PARTY = Pattern.compile("(?im)^\\s*(Consultant|Client|Company)\\s*[:\\-]\\s*(.{2,120})$");
    private static final Pattern CONSULTING_SERVICE = Pattern.compile("(?i)\\b(services|scope of services|consulting services|advisory services)\\b\\s*[:\\-]?\\s*([^\\n]{10,200})");
    private static final Pattern CONSULTING_RATE = Pattern.compile("(?i)\\b(hourly rate|rate of pay|consulting fee|compensation)\\b[^\\d$]{0,40}([\\$€£]?\\s?\\d{1,3}(?:,\\d{3})*(?:\\.\\d{2})?\\s*(?:per\\s*hour|/hour|hourly)?)");
    private static final Pattern CONSULTING_TERM_START = Pattern.compile("(?i)\\b(effective date|commencement date|start date)\\b[^\\n]{0,60}(" + DATE_PATTERN + ")");
    private static final Pattern CONSULTING_TERM_END = Pattern.compile("(?i)\\b(termination date|end date|expiration date)\\b[^\\n]{0,60}(" + DATE_PATTERN + ")");
    private static final Pattern CONSULTING_PAYMENT_TERMS = Pattern.compile("(?i)\\b(payment terms|invoice|paid within|payment due)\\b[^\\n]{0,120}");

    public GeneratedDslDetails convertFromUrl(String url, String rawBody, String contentType) {
        String text = HtmlTextExtractor.toText(contentType, rawBody);
        return convert(url, rawBody, text, null, Map.of());
    }

    public GeneratedDslDetails convertFromUrl(String url, String rawBody, String contentType, String contractTypeOverride, Map<String, String> overrides) {
        String text = HtmlTextExtractor.toText(contentType, rawBody);
        return convert(url, rawBody, text, contractTypeOverride, overrides == null ? Map.of() : overrides);
    }

    private GeneratedDslDetails convert(String url, String rawBody, String text, String contractTypeOverride, Map<String, String> overrides) {
        String filingType = extractFilingType(rawBody, text).orElse("FILING");
        String cik = extractCik(url, text).orElse("unknown");
        String accession = extractAccession(url, text).orElse("unknown");
        String registrant = extractRegistrant(rawBody, text).orElse("Unknown Registrant");
        String reportDate = extractReportDate(text).orElse("");
        String title = extractTitle(rawBody).orElse("");

        String contractName = buildContractName(filingType, cik, accession);

        Map<String, String> parties = new LinkedHashMap<>();
        Map<String, String> terms = new LinkedHashMap<>();
        Map<String, String> extracted = new LinkedHashMap<>();
        terms.put("source_url", safeString(url, 400));
        terms.put("filing_type", safeString(filingType, 32));
        terms.put("cik", safeString(cik, 32));
        terms.put("accession", safeString(accession, 64));
        terms.put("registrant", safeString(registrant, 200));
        if (!reportDate.isBlank()) {
            terms.put("report_date", safeString(reportDate, 64));
        }
        if (!title.isBlank()) {
            terms.put("title", safeString(title, 200));
        }

        String contractType = normalizeContractType(contractTypeOverride, detectContractType(text));
        List<String> required = new ArrayList<>();

        if ("loan".equals(contractType)) {
            extractLoanParties(text, parties, extracted);
            putIfPresent(terms, extracted, "loan_amount", extractLoanAmount(text));
            putIfPresent(terms, extracted, "interest_rate", extractInterestRate(text));
            putIfPresent(terms, extracted, "start_date", extractLoanStartDate(text));
            putIfPresent(terms, extracted, "maturity_date", extractLoanMaturityDate(text));
            putIfPresent(terms, extracted, "payment_schedule", extractLoanPaymentSchedule(text));
            putIfPresent(terms, extracted, "repayment_terms", extractLoanRepaymentTerms(text));
            required = List.of("lender", "borrower", "loan_amount", "interest_rate", "start_date", "maturity_date", "payment_schedule");
        } else if ("consulting".equals(contractType)) {
            extractConsultingParties(text, parties, extracted);
            putIfPresent(terms, extracted, "service_description", extractConsultingService(text));
            putIfPresent(terms, extracted, "hourly_rate", extractConsultingRate(text));
            putIfPresent(terms, extracted, "term_start", extractConsultingTermStart(text));
            putIfPresent(terms, extracted, "term_end", extractConsultingTermEnd(text));
            putIfPresent(terms, extracted, "payment_terms", extractConsultingPaymentTerms(text));
            required = List.of("consultant", "client", "service_description", "hourly_rate", "term_start", "term_end", "payment_terms");
        }

        applyOverrides(contractType, parties, terms, extracted, overrides);
        normalizePartyAddresses(contractType, parties, terms, extracted);

        List<String> missing = new ArrayList<>();
        for (String field : required) {
            String value = isPartyKey(contractType, field) ? parties.get(field) : terms.get(field);
            if (value == null || value.isBlank()) {
                missing.add(field);
                continue;
            }
            if (isPartyKey(contractType, field) && isPlaceholderAddress(value)) {
                missing.add(field);
            }
        }

        String dsl = renderDsl(contractName, parties, terms);
        return new GeneratedDslDetails(contractName, dsl, contractType, extracted, required, missing);
    }

    private static Optional<String> extractFilingType(String rawBody, String text) {
        if (rawBody != null) {
            Matcher m = TYPE_TAG.matcher(rawBody);
            if (m.find()) {
                String type = m.group(1);
                if (type != null && !type.isBlank()) return Optional.of(type.trim());
            }
        }
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (lower.contains("form 6-k") || lower.contains("form 6 k") || lower.contains("6-k")) return Optional.of("6-K");
        if (lower.contains("form 10-k") || lower.contains("10-k")) return Optional.of("10-K");
        if (lower.contains("form 8-k") || lower.contains("8-k")) return Optional.of("8-K");
        return Optional.empty();
    }

    private static Optional<String> extractCik(String url, String text) {
        if (url != null) {
            Matcher m = URL_CIK.matcher(url);
            if (m.find()) {
                return Optional.of(m.group(1));
            }
        }
        if (text != null) {
            Matcher m = Pattern.compile("(?im)^\\s*CIK\\s*[:#]?\\s*(\\d{4,12})\\s*$").matcher(text);
            if (m.find()) {
                return Optional.of(m.group(1));
            }
        }
        return Optional.empty();
    }

    private static Optional<String> extractAccession(String url, String text) {
        if (url != null) {
            Matcher m = URL_ACCESSION.matcher(url);
            if (m.find()) {
                return Optional.of(m.group(1));
            }
        }
        if (text != null) {
            Matcher m = Pattern.compile("(?i)ACCESSION\\s+NUMBER\\s*[:#]?\\s*([0-9-]{18,25})").matcher(text);
            if (m.find()) {
                return Optional.of(m.group(1).replace("-", ""));
            }
        }
        return Optional.empty();
    }

    private static Optional<String> extractRegistrant(String rawBody, String text) {
        if (text != null) {
            Matcher m1 = COMPANY_CONFORMED.matcher(text);
            if (m1.find()) {
                return Optional.of(m1.group(1));
            }
            Matcher m2 = EXACT_NAME.matcher(text);
            if (m2.find()) {
                return Optional.of(m2.group(1));
            }
        }
        if (rawBody != null) {
            Matcher m = Pattern.compile("(?is)\\bRegistrant\\b.{0,50}\\bName\\b.{0,50}\\b([^<\n]{2,200})").matcher(rawBody);
            if (m.find()) {
                return Optional.of(m.group(1));
            }
        }
        return Optional.empty();
    }

    private static Optional<String> extractReportDate(String text) {
        if (text == null) return Optional.empty();
        Matcher m = DATE_OF_REPORT.matcher(text);
        if (m.find()) {
            return Optional.of(m.group(1));
        }
        Matcher iso = Pattern.compile("\\b(20\\d{2}-\\d{2}-\\d{2})\\b").matcher(text);
        if (iso.find()) {
            return Optional.of(iso.group(1));
        }
        return Optional.empty();
    }

    private static Optional<String> extractTitle(String rawBody) {
        if (rawBody == null) return Optional.empty();
        Matcher m = TITLE_TAG.matcher(rawBody);
        if (m.find()) {
            String title = m.group(1);
            if (title != null && !title.isBlank()) return Optional.of(title.trim());
        }
        return Optional.empty();
    }

    private static String buildContractName(String filingType, String cik, String accession) {
        String ft = filingType == null ? "FILING" : filingType.replaceAll("[^A-Za-z0-9]+", "_");
        String name = "SecFiling_" + ft + "_" + cik + "_" + accession;
        name = name.replaceAll("_+", "_");
        name = name.replaceAll("^_+|_+$", "");
        if (name.length() > 60) {
            name = name.substring(0, 60);
        }
        if (!Character.isLetter(name.charAt(0)) && name.charAt(0) != '_') {
            name = "_" + name;
        }
        return name;
    }

    private static String safeString(String s, int maxLen) {
        if (s == null) return "";
        String out = s.replace("\r", " ").replace("\n", " ");
        out = out.replace("\"", "'");
        out = out.replaceAll("\\s+", " ").trim();
        if (out.length() > maxLen) {
            out = out.substring(0, maxLen).trim();
        }
        return out;
    }

    private static String renderDsl(String contractName, Map<String, String> parties, Map<String, String> terms) {
        StringBuilder sb = new StringBuilder();
        sb.append("contract ").append(contractName).append(" {\n");
        sb.append("  parties {\n");
        for (Map.Entry<String, String> entry : parties.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || key.isBlank() || value == null || value.isBlank()) continue;
            sb.append("    ").append(key).append(": \"").append(value).append("\"\n");
        }
        sb.append("  }\n\n");
        sb.append("  terms {\n");
        for (Map.Entry<String, String> entry : terms.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || key.isBlank() || value == null) continue;
            sb.append("    ").append(key).append(": \"").append(value).append("\"\n");
        }
        sb.append("  }\n\n");
        sb.append("  conditions {\n");
        sb.append("    payment_required: false\n");
        sb.append("  }\n");
        sb.append("}\n");
        return sb.toString();
    }

    private static String normalizeContractType(String override, String detected) {
        String candidate = override == null ? "" : override.trim().toLowerCase(Locale.ROOT);
        if ("loan".equals(candidate) || "consulting".equals(candidate)) return candidate;
        return detected == null ? "general" : detected;
    }

    private static String detectContractType(String text) {
        if (text == null) return "general";
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("loan agreement") || lower.contains("promissory") || lower.contains("lender") || lower.contains("borrower")) {
            return "loan";
        }
        if (lower.contains("consulting") || lower.contains("advisor") || lower.contains("consultant") || lower.contains("advisory")) {
            return "consulting";
        }
        return "general";
    }

    private static void extractLoanParties(String text, Map<String, String> parties, Map<String, String> extracted) {
        if (text == null) return;
        Matcher m = LOAN_PARTY.matcher(text);
        while (m.find()) {
            String role = m.group(1);
            String name = m.group(2);
            if (role == null || name == null) continue;
            String key = role.trim().toLowerCase(Locale.ROOT);
            if ("lender".equals(key) || "borrower".equals(key)) {
                String safe = sanitizePartyName(name);
                if (safe.isBlank()) continue;
                parties.put(key, safe);
                extracted.put(key, safe);
            }
        }
        extractLoanPartiesInline(text, parties, extracted);
    }

    private static void extractConsultingParties(String text, Map<String, String> parties, Map<String, String> extracted) {
        if (text == null) return;
        Matcher m = CONSULTING_PARTY.matcher(text);
        while (m.find()) {
            String role = m.group(1);
            String name = m.group(2);
            if (role == null || name == null) continue;
            String key = role.trim().toLowerCase(Locale.ROOT);
            if ("company".equals(key)) {
                key = "client";
            }
            if ("consultant".equals(key) || "client".equals(key)) {
                String safe = safeString(name, 200);
                parties.put(key, safe);
                extracted.put(key, safe);
            }
        }
    }

    private static Optional<String> extractLoanAmount(String text) {
        Optional<String> amount = matchGroup(LOAN_AMOUNT, text, 1);
        if (amount.isPresent()) return amount;
        return extractMaxCurrencyAmount(text);
    }

    private static Optional<String> extractInterestRate(String text) {
        Optional<String> rate = matchGroup(INTEREST_RATE, text, 1);
        if (rate.isPresent()) return Optional.of(normalizePercent(rate.get()));
        Optional<String> alt = matchGroup(INTEREST_RATE_ALT, text, 1);
        return alt.map(FilingToDslService::normalizePercent);
    }

    private static Optional<String> extractLoanStartDate(String text) {
        Optional<String> start = matchGroup(LOAN_START_DATE, text, 2);
        if (start.isPresent()) return Optional.of(normalizeDateString(start.get()));
        Optional<String> label = matchGroup(LOAN_DATE_LABEL, text, 1);
        if (label.isPresent()) return Optional.of(normalizeDateString(label.get()));
        Optional<String> made = matchGroup(LOAN_MADE_DATE, text, 1);
        if (made.isPresent()) return Optional.of(normalizeDateString(made.get()));
        return Optional.empty();
    }

    private static Optional<String> extractLoanMaturityDate(String text) {
        Optional<String> maturity = matchGroup(LOAN_MATURITY_DATE, text, 2);
        if (maturity.isPresent()) return Optional.of(normalizeDateString(maturity.get()));
        Optional<String> schedule = extractScheduleBlock(text);
        if (schedule.isPresent()) {
            Optional<String> last = extractLastDate(schedule.get());
            if (last.isPresent()) return Optional.of(normalizeDateString(last.get()));
        }
        Optional<String> term = matchGroup(LOAN_TERM, text, 0);
        return term.map(value -> value + " from loan date");
    }

    private static Optional<String> extractLoanPaymentSchedule(String text) {
        Optional<String> schedule = matchGroup(LOAN_PAYMENT_SCHEDULE, text, 1);
        if (schedule.isPresent()) return schedule;
        Optional<String> lump = matchGroup(LOAN_LUMP_SUM, text, 1);
        if (lump.isPresent()) return lump.map(value -> value + " at maturity");
        Optional<String> block = extractScheduleBlock(text);
        return block.map(FilingToDslService::normalizeSnippet);
    }

    private static Optional<String> extractLoanRepaymentTerms(String text) {
        Optional<String> terms = matchGroup(LOAN_REPAYMENT_TERMS, text, 0);
        if (terms.isPresent()) return terms;
        Optional<String> term = matchGroup(LOAN_TERM, text, 0);
        return term.map(value -> "repayable in " + value);
    }

    private static Optional<String> extractConsultingService(String text) {
        return matchGroup(CONSULTING_SERVICE, text, 2);
    }

    private static Optional<String> extractConsultingRate(String text) {
        return matchGroup(CONSULTING_RATE, text, 2);
    }

    private static Optional<String> extractConsultingTermStart(String text) {
        return matchGroup(CONSULTING_TERM_START, text, 2);
    }

    private static Optional<String> extractConsultingTermEnd(String text) {
        return matchGroup(CONSULTING_TERM_END, text, 2);
    }

    private static Optional<String> extractConsultingPaymentTerms(String text) {
        return matchGroup(CONSULTING_PAYMENT_TERMS, text, 0);
    }

    private static Optional<String> matchGroup(Pattern pattern, String text, int group) {
        if (text == null) return Optional.empty();
        Matcher m = pattern.matcher(text);
        if (m.find()) {
            String value = group == 0 ? m.group() : m.group(group);
            if (value != null && !value.isBlank()) return Optional.of(value.trim());
        }
        return Optional.empty();
    }

    private static void extractLoanPartiesInline(String text, Map<String, String> parties, Map<String, String> extracted) {
        Matcher among = LOAN_PARTY_AMONG.matcher(text);
        while (among.find()) {
            applyLoanParty(among.group(1), "lender", parties, extracted);
            applyLoanParty(among.group(2), "borrower", parties, extracted);
        }
        Matcher inline = LOAN_PARTY_INLINE.matcher(text);
        while (inline.find()) {
            String name = inline.group(1);
            String role = inline.group(2);
            applyLoanParty(name, role, parties, extracted);
        }
        Matcher here = LOAN_PARTY_HEREINAFTER.matcher(text);
        while (here.find()) {
            String name = here.group(1);
            String role = here.group(2);
            applyLoanParty(name, role, parties, extracted);
        }
    }

    private static Optional<String> extractScheduleBlock(String text) {
        return matchGroup(LOAN_SCHEDULE_BLOCK, text, 1);
    }

    private static Optional<String> extractMaxCurrencyAmount(String text) {
        if (text == null) return Optional.empty();
        Matcher m = LOAN_AMOUNT_ANY.matcher(text);
        String best = null;
        java.math.BigDecimal max = null;
        while (m.find()) {
            String candidate = m.group();
            if (candidate == null) continue;
            java.math.BigDecimal value = parseMoneyValue(candidate);
            if (value == null) continue;
            if (max == null || value.compareTo(max) > 0) {
                max = value;
                best = candidate;
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.trim());
    }

    private static java.math.BigDecimal parseMoneyValue(String raw) {
        if (raw == null) return null;
        String cleaned = raw.replaceAll("[^0-9.]", "");
        if (cleaned.isBlank()) return null;
        try {
            return new java.math.BigDecimal(cleaned);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String normalizePercent(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isBlank()) return "";
        return trimmed.contains("%") ? trimmed : trimmed + "%";
    }

    private static String normalizeDateString(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isBlank()) return trimmed;
        String normalized = trimmed.replaceAll("(?i)\\b(\\d{1,2})(st|nd|rd|th)\\b", "$1");
        normalized = normalized.replaceAll("(?i)\\bday\\s+of\\s+", "");
        return normalized.trim();
    }

    private static String normalizeSnippet(String value) {
        if (value == null) return "";
        String normalized = value.replaceAll("\\s+", " ").trim();
        if (normalized.length() > 300) {
            return normalized.substring(0, 300).trim();
        }
        return normalized;
    }

    private static Optional<String> extractLastDate(String text) {
        if (text == null) return Optional.empty();
        Matcher m = DATE_PATTERN.matcher(text);
        String last = null;
        while (m.find()) {
            last = m.group(1);
        }
        return last == null ? Optional.empty() : Optional.of(last.trim());
    }

    private static void applyLoanParty(String name, String role, Map<String, String> parties, Map<String, String> extracted) {
        if (name == null || role == null) return;
        String key = role.trim().toLowerCase(Locale.ROOT);
        if (!"lender".equals(key) && !"borrower".equals(key)) return;
        if (parties.containsKey(key)) return;
        String safe = sanitizePartyName(name);
        if (safe.isBlank()) return;
        parties.put(key, safe);
        extracted.put(key, safe);
    }

    private static String sanitizePartyName(String name) {
        if (name == null) return "";
        String cleaned = name.replaceAll("[\"'“”]", "").trim();
        cleaned = cleaned.replaceAll("(?i)hereinafter.*", "").trim();
        cleaned = cleaned.replaceAll("(?i)known as.*", "").trim();
        cleaned = cleaned.replaceAll("(?i)referred to as.*", "").trim();
        cleaned = cleaned.replaceAll("\\s+", " ").trim();
        if (cleaned.length() < 3) return "";
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (lower.equals("lender") || lower.equals("borrower") || lower.equals("the parties")) return "";
        return safeString(cleaned, 200);
    }

    private static void putIfPresent(Map<String, String> terms, Map<String, String> extracted, String key, Optional<String> value) {
        if (value.isEmpty()) return;
        String safe = safeString(value.get(), 200);
        if (safe.isBlank()) return;
        terms.put(key, safe);
        extracted.put(key, safe);
    }

    private static void applyOverrides(String contractType, Map<String, String> parties, Map<String, String> terms, Map<String, String> extracted, Map<String, String> overrides) {
        if (overrides == null || overrides.isEmpty()) return;
        for (Map.Entry<String, String> entry : overrides.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || value == null || key.isBlank() || value.isBlank()) continue;
            String safeValue = safeString(value, 200);
            if (isPartyKey(contractType, key)) {
                parties.put(key, safeValue);
            } else {
                terms.put(key, safeValue);
            }
            extracted.put(key, safeValue);
        }
    }

    private static boolean isPartyKey(String contractType, String key) {
        if (key == null) return false;
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        if ("loan".equals(contractType)) {
            return "lender".equals(normalized) || "borrower".equals(normalized);
        }
        if ("consulting".equals(contractType)) {
            return "consultant".equals(normalized) || "client".equals(normalized);
        }
        return false;
    }

    private static void normalizePartyAddresses(String contractType, Map<String, String> parties, Map<String, String> terms, Map<String, String> extracted) {
        if (parties == null || parties.isEmpty()) return;
        if (!"loan".equals(contractType) && !"consulting".equals(contractType)) return;
        for (Map.Entry<String, String> entry : parties.entrySet()) {
            String role = entry.getKey();
            String value = entry.getValue();
            if (role == null || value == null) continue;
            if (ADDRESS_PATTERN.matcher(value.trim()).matches()) continue;
            String nameKey = role.toLowerCase(Locale.ROOT) + "_name";
            String safeName = safeString(value, 200);
            if (!safeName.isBlank()) {
                terms.put(nameKey, safeName);
                extracted.put(nameKey, safeName);
            }
            String placeholder = placeholderAddressFor(role);
            if (placeholder != null) {
                parties.put(role, placeholder);
            }
        }
    }

    private static String placeholderAddressFor(String role) {
        if (role == null) return null;
        String normalized = role.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "lender" -> "0x0000000000000000000000000000000000000001";
            case "borrower" -> "0x0000000000000000000000000000000000000002";
            case "consultant" -> "0x0000000000000000000000000000000000000003";
            case "client" -> "0x0000000000000000000000000000000000000004";
            default -> null;
        };
    }

    private static boolean isPlaceholderAddress(String address) {
        if (address == null) return false;
        String lower = address.trim().toLowerCase(Locale.ROOT);
        return lower.equals("0x0000000000000000000000000000000000000001")
                || lower.equals("0x0000000000000000000000000000000000000002")
                || lower.equals("0x0000000000000000000000000000000000000003")
                || lower.equals("0x0000000000000000000000000000000000000004");
    }

    public record GeneratedDslDetails(
            String contractName,
            String dslText,
            String contractType,
            Map<String, String> extractedTerms,
            List<String> requiredFields,
            List<String> missingFields
    ) {
    }
}
