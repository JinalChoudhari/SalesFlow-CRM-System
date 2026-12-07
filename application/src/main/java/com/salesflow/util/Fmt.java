package com.salesflow.util;

import com.salesflow.service.SettingsService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Exposed to templates as @fmt. */
@Component("fmt")
public class Fmt {
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);
    private final SettingsService settings;

    public Fmt(SettingsService settings) { this.settings = settings; }

    private static BigDecimal toBd(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal b) return b;
        if (o instanceof Number n) return new BigDecimal(n.toString());
        try { return new BigDecimal(o.toString()); } catch (NumberFormatException e) { return BigDecimal.ZERO; }
    }

    public String money(Object v) { return settings.currencySymbol() + IndianFormat.number(toBd(v), 2); }
    public String moneyShort(Object v) { return settings.currencySymbol() + IndianFormat.number(toBd(v), 0); }
    public String number(Object v) { return IndianFormat.number(toBd(v), 0); }
    public String date(LocalDate d) { return d == null ? "-" : D.format(d); }
    public String dateTime(LocalDateTime d) { return d == null ? "-" : DT.format(d); }

    public String pct(Object part, Object total) {
        BigDecimal t = toBd(total);
        if (t.signum() == 0) return "0%";
        return toBd(part).multiply(BigDecimal.valueOf(100)).divide(t, 1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "%";
    }

    public String ago(LocalDateTime t) {
        if (t == null) return "-";
        Duration d = Duration.between(t, LocalDateTime.now());
        long m = d.toMinutes();
        if (m < 1) return "just now";
        if (m < 60) return m + " min ago";
        if (m < 1440) return (m / 60) + " h ago";
        if (m < 43200) return (m / 1440) + " d ago";
        return date(t.toLocalDate());
    }

    public String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] p = name.trim().split("\\s+");
        return (p[0].substring(0, 1) + (p.length > 1 ? p[p.length - 1].substring(0, 1) : "")).toUpperCase();
    }
}
