package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.util.CsvSafe;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

/** CSV / Excel writers plus the column layouts for exports and import templates. */
@Service
public class ExportService {
    public record Table(List<String> headers, List<List<Object>> rows) {}

    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static List<Object> row(Object... v) { return new ArrayList<>(Arrays.asList(v)); }

    public Table leads(List<Lead> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (Lead l : list) rows.add(row(l.getId(), l.getLeadName(), l.getCompany(), l.getEmail(), l.getPhone(),
                l.getSource() == null ? "" : l.getSource().getSourceName(), l.getIndustry(), l.getLocation(), l.getBudget(),
                l.getPriority().getLabel(), l.getStatus().getLabel(), l.getOwner() == null ? "" : l.getOwner().getFullName(), l.getCreatedAt()));
        return new Table(List.of("ID", "Lead name", "Company", "Email", "Phone", "Source", "Industry", "Location", "Budget", "Priority", "Status", "Owner", "Created"), rows);
    }

    public Table customers(List<Customer> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (Customer c : list) rows.add(row(c.getId(), c.getCustomerName(), c.getCompany(), c.getEmail(), c.getPhone(), c.getIndustry(), c.getAddress(),
                c.getStatus().getLabel(), c.getOwner() == null ? "" : c.getOwner().getFullName(), c.getCreatedAt()));
        return new Table(List.of("ID", "Contact name", "Company", "Email", "Phone", "Industry", "Address", "Status", "Owner", "Created"), rows);
    }

    public Table deals(List<Deal> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (Deal d : list) rows.add(row(d.getId(), d.getTitle(), d.getCustomer().getCustomerName(), d.getCustomer().getCompany(), d.getStage(),
                d.getAmount(), d.getProbability(), d.getWeightedValue(), d.getExpectedCloseDate(), d.getOwner().getFullName(), d.getFinalValue(), d.getOutcomeReason(), d.getCreatedAt()));
        return new Table(List.of("ID", "Title", "Customer", "Company", "Stage", "Amount", "Probability %", "Weighted value", "Expected close", "Owner", "Final value", "Outcome reason", "Created"), rows);
    }

    public Table quotations(List<Quotation> list) {
        List<List<Object>> rows = new ArrayList<>();
        for (Quotation q : list) rows.add(row(q.getDisplayNumber(), q.getCustomer().getCustomerName(), q.getDeal() == null ? "" : q.getDeal().getTitle(),
                q.getStatus().getLabel(), q.getIssueDate(), q.getValidUntil(), q.getSubtotal(), q.getDiscountTotal(), q.getTaxTotal(), q.getGrandTotal(), q.getCreatedBy().getFullName()));
        return new Table(List.of("Number", "Customer", "Deal", "Status", "Issued", "Valid until", "Subtotal", "Discount", "Tax", "Grand total", "Created by"), rows);
    }

    public static final Table LEAD_TEMPLATE = new Table(
            List.of("lead_name", "company", "email", "phone", "source", "industry", "location", "requirement", "budget", "priority", "owner_email"),
            List.of(row("Asha Patel", "Patel Traders", "asha@pateltraders.example", "+91 98765 43210", "Website", "Retail", "Pune", "Needs inventory software", "250000", "HIGH", "")));
    public static final Table CUSTOMER_TEMPLATE = new Table(
            List.of("customer_name", "company", "email", "phone", "industry", "address", "status", "owner_email"),
            List.of(row("Ravi Kumar", "Kumar Logistics", "ravi@kumarlogistics.example", "+91 91234 56789", "Logistics", "Hinjewadi, Pune", "NEW", "")));

    public void write(HttpServletResponse resp, String baseName, String format, Table t) throws IOException {
        String safe = baseName.replaceAll("[^A-Za-z0-9_-]", "_") + "_" + LocalDate.now();
        if ("xlsx".equalsIgnoreCase(format)) {
            resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + safe + ".xlsx\"");
            resp.setHeader("X-Content-Type-Options", "nosniff");
            writeXlsx(resp.getOutputStream(), t);
        } else {
            resp.setContentType("text/csv; charset=UTF-8");
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + safe + ".csv\"");
            resp.setHeader("X-Content-Type-Options", "nosniff");
            writeCsv(resp.getOutputStream(), t);
        }
    }

    public void writeCsv(OutputStream os, Table t) throws IOException {
        os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        OutputStreamWriter w = new OutputStreamWriter(os, StandardCharsets.UTF_8);
        try (CSVPrinter p = new CSVPrinter(w, CSVFormat.DEFAULT)) {
            p.printRecord(t.headers());
            for (List<Object> r : t.rows()) p.printRecord(r.stream().map(CsvSafe::cell).toList());
            p.flush();
        }
    }

    public void writeXlsx(OutputStream os, Table t) throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("SalesFlow");
            CellStyle head = wb.createCellStyle();
            Font f = wb.createFont();
            f.setBold(true);
            f.setColor(IndexedColors.WHITE.getIndex());
            head.setFont(f);
            head.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            head.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Row hr = sheet.createRow(0);
            for (int i = 0; i < t.headers().size(); i++) {
                Cell c = hr.createCell(i);
                c.setCellValue(t.headers().get(i));
                c.setCellStyle(head);
            }
            int r = 1;
            for (List<Object> rowData : t.rows()) {
                Row row = sheet.createRow(r++);
                for (int i = 0; i < rowData.size(); i++) {
                    Object v = rowData.get(i);
                    Cell c = row.createCell(i);
                    if (v == null) c.setBlank();
                    else if (v instanceof BigDecimal b) c.setCellValue(b.doubleValue());
                    else if (v instanceof Number n) c.setCellValue(n.doubleValue());
                    else if (v instanceof LocalDate d) c.setCellValue(D.format(d));
                    else if (v instanceof LocalDateTime d) c.setCellValue(DT.format(d));
                    else c.setCellValue(String.valueOf(v));   // written as a string cell, never as a formula
                }
            }
            for (int i = 0; i < t.headers().size(); i++) sheet.autoSizeColumn(i);
            sheet.createFreezePane(0, 1);
            wb.write(os);
        }
    }
}
