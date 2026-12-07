package com.salesflow.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuotationCalculatorTest {
    private static BigDecimal d(String v) { return new BigDecimal(v); }

    @Test
    void calculatesLineDiscountTaxAndTotals() {
        var totals = QuotationCalculator.total(List.of(
                new QuotationCalculator.Line(d("10"), d("15000"), d("5"), d("18")),
                new QuotationCalculator.Line(d("5"), d("12000"), BigDecimal.ZERO, d("18"))));
        assertEquals(d("210000.00"), totals.subtotal());
        assertEquals(d("7500.00"), totals.discountTotal());
        assertEquals(d("36450.00"), totals.taxTotal());
        assertEquals(d("238950.00"), totals.grandTotal());
        assertEquals(2, totals.lines().size());
    }

    @Test
    void handlesNullDiscountAndTax() {
        var r = QuotationCalculator.line(new QuotationCalculator.Line(d("2"), d("99.99"), null, null));
        assertEquals(d("199.98"), r.total());
    }
}
