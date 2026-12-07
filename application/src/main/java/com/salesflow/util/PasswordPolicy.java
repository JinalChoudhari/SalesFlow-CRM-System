package com.salesflow.util;

/** Password policy: 8+ chars with upper, lower, digit and special character. */
public final class PasswordPolicy {
    private PasswordPolicy() {}

    /** @return an error message, or null when the password is acceptable. */
    public static String validate(String p) {
        if (p == null || p.length() < 8) return "Password must be at least 8 characters long.";
        if (p.length() > 72) return "Password must be at most 72 characters long.";
        if (!p.matches(".*[A-Z].*")) return "Password must contain an upper-case letter.";
        if (!p.matches(".*[a-z].*")) return "Password must contain a lower-case letter.";
        if (!p.matches(".*\\d.*")) return "Password must contain a digit.";
        if (!p.matches(".*[^A-Za-z0-9].*")) return "Password must contain a special character.";
        return null;
    }
}
