package com.salesflow.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Server-side quotation maths. Line discount is a percentage; tax is applied after discount. */
public final class QuotationCalculator {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private QuotationCalculator() {}

    public record Line(BigDecimal quantity, BigDecimal unitPrice, BigDecimal discountPercent, BigDecimal taxRate) {}
    public record LineResult(BigDecimal gross, BigDecimal discount, BigDecimal tax, BigDecimal total) {}
    public record Totals(BigDecimal subtotal, BigDecimal discountTotal, BigDecimal taxTotal, BigDecimal grandTotal, List<LineResult> lines) {}

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    private static BigDecimal r2(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }

    public static LineResult line(Line l) {
        BigDecimal gross = r2(nz(l.quantity()).multiply(nz(l.unitPrice())));
        BigDecimal discount = r2(gross.multiply(nz(l.discountPercent())).divide(HUNDRED, 4, RoundingMode.HALF_UP));
        BigDecimal net = gross.subtract(discount);
        BigDecimal tax = r2(net.multiply(nz(l.taxRate())).divide(HUNDRED, 4, RoundingMode.HALF_UP));
        return new LineResult(gross, discount, tax, r2(net.add(tax)));
    }

    public static Totals total(List<Line> lines) {
        BigDecimal sub = BigDecimal.ZERO, disc = BigDecimal.ZERO, tax = BigDecimal.ZERO, grand = BigDecimal.ZERO;
        List<LineResult> results = new ArrayList<>();
        for (Line l : lines) {
            LineResult lr = line(l);
            results.add(lr);
            sub = sub.add(lr.gross()); disc = disc.add(lr.discount()); tax = tax.add(lr.tax()); grand = grand.add(lr.total());
        }
        return new Totals(r2(sub), r2(disc), r2(tax), r2(grand), results);
    }
}
