package com.salesflow.util;

import java.util.Locale;

public final class FileNames {
    private FileNames() {}

    /** Display name only: strips any path and control/unsafe characters. */
    public static String safeDisplayName(String original) {
        if (original == null) return "file";
        String n = original.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1);
        n = n.replaceAll("[\\p{Cntrl}<>:\"|?*]", "_").trim();
        if (n.isEmpty() || n.equals(".") || n.equals("..")) n = "file";
        return n.length() > 150 ? n.substring(n.length() - 150) : n;
    }

    public static String extension(String name) {
        if (name == null) return "";
        int i = name.lastIndexOf('.');
        return i < 0 || i == name.length() - 1 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    /** Value safe for a Content-Disposition filename parameter. */
    public static String headerSafe(String name) { return safeDisplayName(name).replaceAll("[^A-Za-z0-9._ -]", "_"); }
}
