package com.salesflow.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Indian digit grouping (1,00,000.00). */
public final class IndianFormat {
    private IndianFormat() {}

    public static String number(BigDecimal value, int scale) {
        if (value == null) return "0" + (scale > 0 ? "." + "0".repeat(scale) : "");
        BigDecimal v = value.setScale(scale, RoundingMode.HALF_UP);
        boolean neg = v.signum() < 0;
        String plain = v.abs().toPlainString();
        String intPart = plain.contains(".") ? plain.substring(0, plain.indexOf('.')) : plain;
        String frac = plain.contains(".") ? plain.substring(plain.indexOf('.')) : "";
        String grouped;
        if (intPart.length() <= 3) grouped = intPart;
        else {
            String last3 = intPart.substring(intPart.length() - 3);
            String rest = intPart.substring(0, intPart.length() - 3);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < rest.length(); i++) {
                if (i > 0 && (rest.length() - i) % 2 == 0) sb.append(',');
                sb.append(rest.charAt(i));
            }
            grouped = sb + "," + last3;
        }
        return (neg ? "-" : "") + grouped + frac;
    }
}
