package com.salesflow.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.salesflow.util.IndianFormat;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Service;

@Service
public class ReportPdfService {
    private static final Color NAVY = new Color(0x17, 0x18, 0x27);
    private static final Color ROSE = new Color(0xB7, 0x6E, 0x79);
    private static final Color BLUSH = new Color(0xF5, 0xE9, 0xE9);
    private final SettingsService settings;

    public ReportPdfService(SettingsService settings) { this.settings = settings; }

    public byte[] render(ReportService.ReportData d) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4.rotate(), 36, 36, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font h1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, NAVY);
            Font h2 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, ROSE);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.DARK_GRAY);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);
            Font white = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
            doc.add(new Paragraph(settings.get("company.name", "SalesFlow") + " - " + d.title(), h1));
            doc.add(new Paragraph("Period: " + d.from() + " to " + d.to() + "    Generated: "
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")), small));
            doc.add(new Paragraph(" "));
            if (!d.kpis().isEmpty()) {
                PdfPTable k = new PdfPTable(Math.min(4, d.kpis().size()));
                k.setWidthPercentage(100);
                d.kpis().forEach((label, value) -> {
                    PdfPCell c = new PdfPCell();
                    c.setBackgroundColor(BLUSH); c.setBorderColor(Color.WHITE); c.setPadding(7);
                    c.addElement(new Paragraph(label, small));
                    c.addElement(new Paragraph(value, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, NAVY)));
                    k.addCell(c);
                });
                k.completeRow();
                doc.add(k);
            }
            for (ReportService.Section s : d.sections()) {
                doc.add(new Paragraph(" "));
                doc.add(new Paragraph(s.title(), h2));
                if (s.rows().isEmpty()) { doc.add(new Paragraph("No data for this period.", small)); continue; }
                PdfPTable t = new PdfPTable(s.headers().size());
                t.setWidthPercentage(100);
                t.setSpacingBefore(4);
                for (String h : s.headers()) {
                    PdfPCell c = new PdfPCell(new Phrase(h, white));
                    c.setBackgroundColor(NAVY); c.setPadding(4); c.setBorder(Rectangle.NO_BORDER);
                    t.addCell(c);
                }
                for (var row : s.rows()) {
                    for (int i = 0; i < s.headers().size(); i++) {
                        Object v = i < row.size() ? row.get(i) : null;
                        String text = v == null ? "-" : (v instanceof BigDecimal b ? (s.moneyCols().contains(i) ? "INR " : "") + IndianFormat.number(b, 2) : String.valueOf(v));
                        PdfPCell c = new PdfPCell(new Phrase(text, normal));
                        c.setPadding(4); c.setBorderColor(BLUSH);
                        if (v instanceof Number) c.setHorizontalAlignment(Element.ALIGN_RIGHT);
                        t.addCell(c);
                    }
                }
                doc.add(t);
            }
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Could not generate the report PDF", e);
        }
    }
}
