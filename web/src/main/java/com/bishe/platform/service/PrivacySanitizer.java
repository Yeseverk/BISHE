package com.bishe.platform.service;

import java.util.regex.Pattern;

public final class PrivacySanitizer {
    private static final Pattern EMAIL = Pattern.compile("(?i)([a-z0-9._%+-]{1,64})@([a-z0-9.-]{2,80}\\.[a-z]{2,16})");
    private static final Pattern LONG_NUMBER = Pattern.compile("(?<!\\d)(\\d{7,})(?!\\d)");

    private PrivacySanitizer() {
    }

    public static String maskContact(String contact) {
        if (contact == null || contact.isBlank()) {
            return "学生用户";
        }
        String value = contact.trim();
        if (value.contains("@")) {
            return EMAIL.matcher(value).replaceAll(match -> {
                String name = match.group(1);
                String domain = match.group(2);
                String safeName = name.length() <= 2 ? name.charAt(0) + "***" : name.substring(0, 2) + "***";
                return safeName + "@" + domain;
            });
        }
        String digits = value.replaceAll("\\D", "");
        if (digits.length() >= 7 && digits.length() == value.length()) {
            if (digits.length() <= 8) {
                return digits.substring(0, 2) + "***" + digits.substring(digits.length() - 2);
            }
            return digits.substring(0, 3) + "****" + digits.substring(digits.length() - 4);
        }
        if (value.length() <= 4) {
            return "学生用户";
        }
        return value.substring(0, 2) + "***" + value.substring(value.length() - 2);
    }

    public static String maskSensitiveText(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String maskedEmails = EMAIL.matcher(text).replaceAll(match -> {
            String name = match.group(1);
            String domain = match.group(2);
            String safeName = name.length() <= 2 ? name.charAt(0) + "***" : name.substring(0, 2) + "***";
            return safeName + "@" + domain;
        });
        return LONG_NUMBER.matcher(maskedEmails).replaceAll(match -> {
            String value = match.group(1);
            if (value.length() <= 8) {
                return value.substring(0, 2) + "***" + value.substring(value.length() - 2);
            }
            return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
        });
    }

    public static String maskVerificationCode(String code) {
        if (code == null || code.isBlank()) {
            return "";
        }
        return "*".repeat(code.length());
    }
}
