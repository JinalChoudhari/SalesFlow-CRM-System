package com.salesflow.util;

import java.util.regex.Pattern;

/** Normalisation helpers used by duplicate detection and import validation. */
public final class Normalizer {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+'-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private Normalizer() {}

    /** Trim; blank becomes null. */
    public static String text(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    /** Trim + lower-case; blank becomes null. */
    public static String email(String s) {
        String t = text(s);
        return t == null ? null : t.toLowerCase();
    }

    /** Digits only, last 10 digits kept (drops country codes / separators); blank becomes null. */
    public static String phone(String s) {
        if (s == null) return null;
        String digits = s.replaceAll("\\D", "");
        if (digits.isEmpty()) return null;
        return digits.length() > 10 ? digits.substring(digits.length() - 10) : digits;
    }

    public static boolean isValidEmail(String s) { return s != null && EMAIL.matcher(s.trim()).matches(); }

    public static boolean isValidPhone(String s) {
        if (s == null) return false;
        String digits = s.replaceAll("\\D", "");
        return digits.length() >= 7 && digits.length() <= 15 && s.matches("^[0-9+()\\-.\\s]+$");
    }
}
