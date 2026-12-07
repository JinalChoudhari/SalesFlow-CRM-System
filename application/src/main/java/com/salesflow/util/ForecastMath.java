package com.salesflow.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Weighted forecast = amount x probability%. Not a guarantee of revenue. */
public final class ForecastMath {
    private ForecastMath() {}

    public static BigDecimal weighted(BigDecimal amount, int probabilityPercent) {
        if (amount == null) return BigDecimal.ZERO.setScale(2);
        int p = Math.max(0, Math.min(100, probabilityPercent));
        return amount.multiply(BigDecimal.valueOf(p)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
