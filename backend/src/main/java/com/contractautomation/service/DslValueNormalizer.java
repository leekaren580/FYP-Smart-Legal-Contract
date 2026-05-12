package com.contractautomation.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DslValueNormalizer {
    private static final Pattern ETH_PATTERN = Pattern.compile("([0-9.]+)\\s*ETH");
    private static final Pattern DURATION_PATTERN = Pattern.compile("([0-9]+)\\s*(days?|hours?|minutes?|seconds?)");
    private static final Pattern ADDRESS_PATTERN = Pattern.compile("0x[a-fA-F0-9]{40}");
    private static final Pattern INTEGER_PATTERN = Pattern.compile("[0-9]+");

    public static Object normalize(Object value) {
        if (value == null) return null;
        if (value instanceof Boolean) return value;
        if (value instanceof Number) return value;

        String strValue = value.toString().trim();
        if (strValue.isEmpty()) return "";

        Matcher ethMatcher = ETH_PATTERN.matcher(strValue);
        if (ethMatcher.matches()) {
            BigDecimal ethAmount = new BigDecimal(ethMatcher.group(1));
            BigDecimal wei = ethAmount.multiply(new BigDecimal("1000000000000000000"));
            return wei.toBigInteger();
        }

        Matcher durationMatcher = DURATION_PATTERN.matcher(strValue);
        if (durationMatcher.matches()) {
            long amount = Long.parseLong(durationMatcher.group(1));
            String unit = durationMatcher.group(2).toLowerCase();

            return switch (unit) {
                case "day", "days" -> amount * 24 * 60 * 60;
                case "hour", "hours" -> amount * 60 * 60;
                case "minute", "minutes" -> amount * 60;
                default -> amount;
            };
        }

        if (ADDRESS_PATTERN.matcher(strValue).matches()) {
            return strValue;
        }

        if (strValue.matches("\\d{4}-\\d{2}-\\d{2}")) {
            LocalDate date = LocalDate.parse(strValue);
            return date.toEpochDay() * 24 * 60 * 60;
        }

        if (INTEGER_PATTERN.matcher(strValue).matches()) {
            return new BigInteger(strValue);
        }

        return strValue;
    }
}

