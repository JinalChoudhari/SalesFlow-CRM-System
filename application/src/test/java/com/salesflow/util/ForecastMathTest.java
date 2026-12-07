package com.salesflow.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ForecastMathTest {
    @Test
    void weightedValueMatchesSynopsisExample() {
        assertEquals(new BigDecimal("60000.00"), ForecastMath.weighted(new BigDecimal("100000"), 60));
    }

    @Test
    void clampsProbabilityAndHandlesNull() {
        assertEquals(new BigDecimal("500.00"), ForecastMath.weighted(new BigDecimal("500"), 150));
        assertEquals(new BigDecimal("0.00"), ForecastMath.weighted(new BigDecimal("500"), -5));
        assertEquals(new BigDecimal("0.00"), ForecastMath.weighted(null, 50));
    }
}
