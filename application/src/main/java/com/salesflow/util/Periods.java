package com.salesflow.util;

import java.time.LocalDate;
import java.time.Month;

public final class Periods {
    private Periods() {}
    public static LocalDate monthStart(LocalDate d) { return d.withDayOfMonth(1); }
    public static LocalDate monthEnd(LocalDate d) { return d.withDayOfMonth(d.lengthOfMonth()); }
    public static LocalDate quarterStart(LocalDate d) { return LocalDate.of(d.getYear(), ((d.getMonthValue() - 1) / 3) * 3 + 1, 1); }
    public static LocalDate quarterEnd(LocalDate d) { LocalDate s = quarterStart(d).plusMonths(2); return monthEnd(s); }
}
