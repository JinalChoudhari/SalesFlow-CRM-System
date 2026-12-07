package com.salesflow.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.salesflow.model.Quotation;
import com.salesflow.model.QuotationItem;
import com.salesflow.util.IndianFormat;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** Generates professional PDF quotations with OpenPDF. */
@Service
public class QuotationPdfService {
    private static final Color NAVY = new Color(0x17, 0x18, 0x27);
    private static final Color ROSE = new Color(0xB7, 0x6E, 0x79);
    private static final Color BLUSH = new Color(0xF5, 0xE9, 0xE9);
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private final SettingsService settings;

    public QuotationPdfService(SettingsService settings) { this.settings = settings; }

    private static String inr(BigDecimal v) { return "INR " + IndianFormat.number(v, 2); }

    public byte[] render(Quotation q) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4, 40, 40, 45, 45);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font h1 = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, NAVY);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, NAVY);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);
            Font white = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

            PdfPTable head = new PdfPTable(new float[]{3f, 2f});
            head.setWidthPercentage(100);
            PdfPCell left = noBorder();
            left.addElement(new Paragraph(settings.get("company.name", "SalesFlow"), h1));
            left.addElement(new Paragraph(settings.get("company.address", ""), normal));
            left.addElement(new Paragraph(settings.get("company.email", "") + "   " + settings.get("company.phone", ""), normal));
            head.addCell(left);
            PdfPCell right = noBorder();
            right.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph t = new Paragraph("QUOTATION", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, ROSE));
            t.setAlignment(Element.ALIGN_RIGHT);
            right.addElement(t);
            right.addElement(rightPara("No: " + q.getDisplayNumber(), bold));
            right.addElement(rightPara("Date: " + DF.format(q.getIssueDate()), normal));
            right.addElement(rightPara("Valid until: " + DF.format(q.getValidUntil()), normal));
            right.addElement(rightPara("Status: " + q.getStatus().getLabel(), normal));
            head.addCell(right);
            doc.add(head);
            doc.add(new Paragraph(" "));

            PdfPTable parties = new PdfPTable(new float[]{1f, 1f});
            parties.setWidthPercentage(100);
            PdfPCell bill = new PdfPCell();
            bill.setBackgroundColor(BLUSH); bill.setBorder(Rectangle.NO_BORDER); bill.setPadding(8);
            bill.addElement(new Paragraph("Quotation for", small));
            bill.addElement(new Paragraph(q.getCustomer().getCustomerName(), bold));
            if (q.getCustomer().getCompany() != null) bill.addElement(new Paragraph(q.getCustomer().getCompany(), normal));
            if (q.getBillingDetails() != null) bill.addElement(new Paragraph(q.getBillingDetails(), normal));
            else if (q.getCustomer().getAddress() != null) bill.addElement(new Paragraph(q.getCustomer().getAddress(), normal));
            parties.addCell(bill);
            PdfPCell contact = new PdfPCell();
            contact.setBackgroundColor(BLUSH); contact.setBorder(Rectangle.NO_BORDER); contact.setPadding(8);
            contact.addElement(new Paragraph("Contact", small));
            String ct = q.getContactDetails() != null ? q.getContactDetails()
                    : (nz(q.getCustomer().getEmail()) + (q.getCustomer().getPhone() != null ? "  " + q.getCustomer().getPhone() : ""));
            contact.addElement(new Paragraph(ct, normal));
            if (q.getDeal() != null) contact.addElement(new Paragraph("Deal: " + q.getDeal().getTitle(), normal));
            parties.addCell(contact);
            doc.add(parties);
            doc.add(new Paragraph(" "));

            PdfPTable items = new PdfPTable(new float[]{0.5f, 3.6f, 0.9f, 1.5f, 0.9f, 0.9f, 1.7f});
            items.setWidthPercentage(100);
            for (String h : new String[]{"#", "Item", "Qty", "Unit price", "Disc %", "Tax %", "Line total"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, white));
                c.setBackgroundColor(NAVY); c.setPadding(5); c.setBorder(Rectangle.NO_BORDER);
                items.addCell(c);
            }
            int n = 1;
            for (QuotationItem i : q.getItems()) {
                items.addCell(cell(String.valueOf(n++), normal, Element.ALIGN_LEFT));
                PdfPCell name = new PdfPCell();
                name.setPadding(5); name.setBorderColor(BLUSH);
                name.addElement(new Paragraph(i.getNameSnapshot() + (i.getSkuSnapshot() != null ? "  (" + i.getSkuSnapshot() + ")" : ""), bold));
                if (i.getDescriptionSnapshot() != null) name.addElement(new Paragraph(i.getDescriptionSnapshot(), small));
                items.addCell(name);
                items.addCell(cell(i.getQuantity().stripTrailingZeros().toPlainString(), normal, Element.ALIGN_RIGHT));
                items.addCell(cell(IndianFormat.number(i.getUnitPriceSnapshot(), 2), normal, Element.ALIGN_RIGHT));
                items.addCell(cell(i.getDiscountPercent().stripTrailingZeros().toPlainString(), normal, Element.ALIGN_RIGHT));
                items.addCell(cell(i.getTaxRate().stripTrailingZeros().toPlainString(), normal, Element.ALIGN_RIGHT));
                items.addCell(cell(IndianFormat.number(i.getLineTotal(), 2), normal, Element.ALIGN_RIGHT));
            }
            doc.add(items);

            PdfPTable totals = new PdfPTable(new float[]{3f, 2f});
            totals.setWidthPercentage(45);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setSpacingBefore(8);
            totals.addCell(cell("Subtotal", normal, Element.ALIGN_LEFT)); totals.addCell(cell(inr(q.getSubtotal()), normal, Element.ALIGN_RIGHT));
            totals.addCell(cell("Discount", normal, Element.ALIGN_LEFT)); totals.addCell(cell("- " + inr(q.getDiscountTotal()), normal, Element.ALIGN_RIGHT));
            totals.addCell(cell("Tax", normal, Element.ALIGN_LEFT)); totals.addCell(cell(inr(q.getTaxTotal()), normal, Element.ALIGN_RIGHT));
            PdfPCell g1 = cell("Grand total", white, Element.ALIGN_LEFT); g1.setBackgroundColor(ROSE);
            PdfPCell g2 = cell(inr(q.getGrandTotal()), white, Element.ALIGN_RIGHT); g2.setBackgroundColor(ROSE);
            totals.addCell(g1); totals.addCell(g2);
            doc.add(totals);

            if (q.getTerms() != null) {
                doc.add(new Paragraph(" "));
                doc.add(new Paragraph("Terms & conditions", bold));
                doc.add(new Paragraph(q.getTerms(), normal));
            }
            if (q.getNotes() != null) {
                doc.add(new Paragraph(" "));
                doc.add(new Paragraph("Notes", bold));
                doc.add(new Paragraph(q.getNotes(), normal));
            }
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("This is a system-generated quotation prepared by " + q.getCreatedBy().getFullName() + ".", small));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Could not generate the quotation PDF", e);
        }
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static PdfPCell noBorder() { PdfPCell c = new PdfPCell(); c.setBorder(Rectangle.NO_BORDER); return c; }

    private static Paragraph rightPara(String text, Font f) { Paragraph p = new Paragraph(text, f); p.setAlignment(Element.ALIGN_RIGHT); return p; }

    private static PdfPCell cell(String text, Font f, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, f));
        c.setPadding(5); c.setHorizontalAlignment(align); c.setBorderColor(BLUSH);
        return c;
    }
}
