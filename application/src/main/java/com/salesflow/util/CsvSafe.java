package com.salesflow.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Prevents spreadsheet formula injection in exported cells. */
public final class CsvSafe {
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private CsvSafe() {}

    public static String cell(Object o) {
        if (o == null) return "";
        String s;
        if (o instanceof LocalDate d) s = D.format(d);
        else if (o instanceof LocalDateTime dt) s = DT.format(dt);
        else if (o instanceof java.math.BigDecimal b) s = b.toPlainString();
        else if (o instanceof Enum<?> e) s = e.name();
        else s = o.toString();
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0 && !isNumber(s)) return "'" + s;
        return s;
    }

    private static boolean isNumber(String s) {
        try { new java.math.BigDecimal(s); return true; } catch (NumberFormatException e) { return false; }
    }
}
