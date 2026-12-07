package com.salesflow.service;

import com.salesflow.dto.CustomerForm;
import com.salesflow.dto.LeadForm;
import com.salesflow.model.*;
import com.salesflow.repository.LeadSourceRepository;
import com.salesflow.util.FileNames;
import com.salesflow.util.Normalizer;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Validated, previewed, all-or-nothing import of leads and customers from .csv / .xlsx files. */
@Service
@RequiredArgsConstructor
public class ImportService {
    public static final int MAX_ROWS = 5000;
    private static final Set<String> LEAD_COLS = Set.of("lead_name", "company", "email", "phone", "source", "industry", "location", "requirement", "budget", "priority", "owner_email");
    private static final Set<String> CUSTOMER_COLS = Set.of("customer_name", "company", "email", "phone", "industry", "address", "status", "owner_email");

    private final LeadService leadService;
    private final CustomerService customerService;
    private final DuplicateService duplicates;
    private final LeadSourceRepository sources;
    private final AccessService access;
    private final AuditService audit;
    private final SettingsService settings;

    public static class ImportRow implements Serializable {
        public int rowNumber; public Map<String, String> data = new LinkedHashMap<>();
        public String status = "OK";   // OK, ERROR, DUPLICATE
        public List<String> errors = new ArrayList<>();
        public String duplicateInfo;
        public int getRowNumber() { return rowNumber; }
        public Map<String, String> getData() { return data; }
        public String getStatus() { return status; }
        public List<String> getErrors() { return errors; }
        public String getDuplicateInfo() { return duplicateInfo; }
    }

    public static class ImportPreview implements Serializable {
        public String type; public String fileName; public List<String> headers = new ArrayList<>();
        public List<ImportRow> rows = new ArrayList<>();
        public String getType() { return type; }
        public String getFileName() { return fileName; }
        public List<String> getHeaders() { return headers; }
        public List<ImportRow> getRows() { return rows; }
        public long count(String status) { return rows.stream().filter(r -> r.status.equals(status)).count(); }
        public long getOkCount() { return count("OK"); }
        public long getErrorCount() { return count("ERROR"); }
        public long getDuplicateCount() { return count("DUPLICATE"); }
    }

    public record ImportResult(int created, int skipped) {}

    private record Parsed(int rowNumber, Map<String, String> values, List<String> errors) {}

    // ---------------------------------------------------------------- parsing

    private static String normHeader(String h) {
        return h == null ? "" : h.replace("\uFEFF", "").trim().toLowerCase(Locale.ROOT).replaceAll("[\\s-]+", "_");
    }

    public ImportPreview preview(User me, String type, MultipartFile file) {
        if (!"LEAD".equals(type) && !"CUSTOMER".equals(type)) throw new BusinessException("Choose what to import.");
        if (file == null || file.isEmpty()) throw new BusinessException("Choose a .csv or .xlsx file.");
        if (file.getSize() > settings.maxUploadBytes()) throw new BusinessException("The file is larger than " + (settings.maxUploadBytes() / 1024 / 1024) + " MB.");
        String name = FileNames.safeDisplayName(file.getOriginalFilename());
        String ext = FileNames.extension(name);
        if (!ext.equals("csv") && !ext.equals("xlsx")) throw new BusinessException("Only .csv and .xlsx files can be imported.");
        boolean leads = "LEAD".equals(type);
        Set<String> allowed = leads ? LEAD_COLS : CUSTOMER_COLS;
        String required = leads ? "lead_name" : "customer_name";

        List<String> headers = new ArrayList<>();
        List<Parsed> parsed;
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(8);
            boolean zip = head.length >= 4 && head[0] == 'P' && head[1] == 'K';
            if (ext.equals("xlsx") && !zip) throw new BusinessException("The file is not a valid .xlsx workbook.");
            if (ext.equals("csv") && (zip || containsNul(head))) throw new BusinessException("The file is not a valid text CSV.");
        } catch (IOException e) { throw new BusinessException("The file could not be read."); }
        try (InputStream in = file.getInputStream()) {
            parsed = ext.equals("csv") ? parseCsv(in, headers) : parseXlsx(in, headers);
        } catch (BusinessException e) { throw e;
        } catch (Exception e) { throw new BusinessException("The file could not be parsed: it may be corrupted or not a real spreadsheet."); }

        if (!headers.contains(required)) throw new BusinessException("Missing required column \"" + required + "\". Download the template for the expected layout.");
        if (parsed.isEmpty()) throw new BusinessException("The file has no data rows.");
        if (parsed.size() > MAX_ROWS) throw new BusinessException("Too many rows (limit " + MAX_ROWS + ").");

        ImportPreview prev = new ImportPreview();
        prev.type = type; prev.fileName = name;
        prev.headers = headers.stream().filter(allowed::contains).toList();
        Map<String, Integer> seenKeys = new HashMap<>();
        for (Parsed p : parsed) {
            ImportRow r = new ImportRow();
            r.rowNumber = p.rowNumber();
            for (String h : prev.headers) r.data.put(h, Optional.ofNullable(p.values().get(h)).orElse(""));
            r.errors.addAll(p.errors());
            if (leads) validateLead(me, r); else validateCustomer(me, r);
            if (r.errors.isEmpty()) {
                String email = Normalizer.email(r.data.get("email")), phone = Normalizer.phone(r.data.get("phone"));
                String dupInFile = null;
                for (String k : new String[]{email == null ? null : "e:" + email, phone == null ? null : "p:" + phone}) {
                    if (k == null) continue;
                    Integer first = seenKeys.putIfAbsent(k, r.rowNumber);
                    if (first != null) dupInFile = "Same email/phone as row " + first + " in this file";
                }
                List<DuplicateService.Match> m = duplicates.find(me, leads ? EntityType.LEAD : EntityType.CUSTOMER, null, r.data.get("email"),
                        r.data.get("phone"), r.data.get("company"), r.data.get(leads ? "lead_name" : "customer_name"));
                if (dupInFile != null || !m.isEmpty()) {
                    r.status = "DUPLICATE";
                    List<String> info = new ArrayList<>();
                    if (dupInFile != null) info.add(dupInFile);
                    m.stream().limit(2).forEach(x -> info.add(x.type().getLabel() + " #" + x.id() + " (" + x.reason() + ")"));
                    r.duplicateInfo = String.join("; ", info);
                }
            } else r.status = "ERROR";
            prev.rows.add(r);
        }
        return prev;
    }

    private static boolean containsNul(byte[] b) { for (byte x : b) if (x == 0) return true; return false; }

    private List<Parsed> parseCsv(InputStream in, List<String> headersOut) throws IOException {
        CSVFormat fmt = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).setTrim(true).setAllowMissingColumnNames(true).build();
        List<Parsed> out = new ArrayList<>();
        try (CSVParser parser = CSVParser.parse(new InputStreamReader(in, StandardCharsets.UTF_8), fmt)) {
            List<String> raw = parser.getHeaderNames();
            for (String h : raw) headersOut.add(normHeader(h));
            for (CSVRecord rec : parser) {
                if (out.size() > MAX_ROWS) break;
                Map<String, String> vals = new LinkedHashMap<>();
                List<String> errs = new ArrayList<>();
                for (int i = 0; i < headersOut.size() && i < rec.size(); i++) {
                    String v = rec.get(i);
                    if (v != null && v.startsWith("=")) errs.add("Formulas are not allowed (column " + headersOut.get(i) + ")");
                    vals.put(headersOut.get(i), v == null ? "" : v.trim());
                }
                out.add(new Parsed((int) rec.getRecordNumber() + 1, vals, errs));
            }
        }
        return out;
    }

    private List<Parsed> parseXlsx(InputStream in, List<String> headersOut) throws IOException {
        List<Parsed> out = new ArrayList<>();
        try (Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter(Locale.ENGLISH);
            Row hr = sheet.getRow(sheet.getFirstRowNum());
            if (hr == null) return out;
            int cols = hr.getLastCellNum();
            for (int c = 0; c < cols; c++) headersOut.add(normHeader(hr.getCell(c) == null ? "" : fmt.formatCellValue(hr.getCell(c))));
            for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                if (out.size() > MAX_ROWS) break;
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, String> vals = new LinkedHashMap<>();
                List<String> errs = new ArrayList<>();
                boolean any = false;
                for (int c = 0; c < cols; c++) {
                    Cell cell = row.getCell(c);
                    String v = "";
                    if (cell != null) {
                        if (cell.getCellType() == CellType.FORMULA) errs.add("Formulas are not allowed (column " + headersOut.get(c) + ")");
                        else v = fmt.formatCellValue(cell).trim();
                    }
                    if (!v.isEmpty()) any = true;
                    vals.put(headersOut.get(c), v);
                }
                if (any || !errs.isEmpty()) out.add(new Parsed(r + 1, vals, errs));
            }
        }
        return out;
    }

    // ------------------------------------------------------------- validation

    private void commonChecks(ImportRow r, String nameCol) {
        String name = r.data.get(nameCol);
        if (name == null || name.isBlank()) r.errors.add("Name is required (" + nameCol + ")");
        else if (name.length() > 120) r.errors.add("Name is longer than 120 characters");
        String email = r.data.get("email"), phone = r.data.get("phone");
        if (email != null && !email.isBlank() && (!Normalizer.isValidEmail(email) || email.length() > 150)) r.errors.add("Invalid email format");
        if (phone != null && !phone.isBlank() && !Normalizer.isValidPhone(phone)) r.errors.add("Invalid phone number");
        for (String k : List.of("company", "industry")) {
            String v = r.data.get(k);
            if (v != null && v.length() > 150) r.errors.add(k + " is too long");
        }
    }

    private void validateLead(User me, ImportRow r) {
        commonChecks(r, "lead_name");
        String src = r.data.get("source");
        if (src != null && !src.isBlank() && sources.findBySourceNameIgnoreCase(src).filter(LeadSource::isActive).isEmpty()) r.errors.add("Unknown lead source \"" + src + "\"");
        String pr = r.data.get("priority");
        if (pr != null && !pr.isBlank() && Arrays.stream(Priority.values()).noneMatch(p -> p.name().equalsIgnoreCase(pr.trim()))) r.errors.add("Priority must be High, Medium or Low");
        String b = r.data.get("budget");
        if (b != null && !b.isBlank()) {
            try { if (new BigDecimal(b.replace(",", "")).signum() < 0) r.errors.add("Budget cannot be negative"); }
            catch (NumberFormatException e) { r.errors.add("Budget must be a number"); }
        }
        checkOwner(me, r);
    }

    private void validateCustomer(User me, ImportRow r) {
        commonChecks(r, "customer_name");
        String st = r.data.get("status");
        if (st != null && !st.isBlank() && Arrays.stream(CustomerStatus.values()).noneMatch(s -> s.name().equalsIgnoreCase(st.trim().replace('-', '_').replace(' ', '_')))) {
            r.errors.add("Status must be one of New, Active, Regular, High_Value, Inactive");
        }
        checkOwner(me, r);
    }

    private void checkOwner(User me, ImportRow r) {
        String oe = r.data.get("owner_email");
        if (oe == null || oe.isBlank()) return;
        if (resolveOwner(me, oe) == null) r.errors.add("Owner \"" + oe + "\" is not a user you can assign to");
    }

    private User resolveOwner(User me, String email) {
        return access.assignableUsers(me).stream().filter(u -> u.getEmail().equalsIgnoreCase(email.trim())).findFirst().orElse(null);
    }

    // ----------------------------------------------------------------- commit

    @Transactional
    public ImportResult commit(User me, ImportPreview p, boolean includeDuplicates) {
        boolean leads = "LEAD".equals(p.type);
        int created = 0, skipped = 0;
        for (ImportRow r : p.rows) {
            if (r.status.equals("ERROR")) { skipped++; continue; }
            if (r.status.equals("DUPLICATE")) {
                List<DuplicateService.Match> m = duplicates.find(me, leads ? EntityType.LEAD : EntityType.CUSTOMER, null, r.data.get("email"),
                        r.data.get("phone"), r.data.get("company"), r.data.get(leads ? "lead_name" : "customer_name"));
                if (!includeDuplicates) {
                    if (!m.isEmpty()) duplicates.logReview(me, leads ? EntityType.LEAD : EntityType.CUSTOMER, null, m, "SKIPPED", "Skipped during import (row " + r.rowNumber + ")");
                    skipped++; continue;
                }
                if (!m.isEmpty()) duplicates.logReview(me, leads ? EntityType.LEAD : EntityType.CUSTOMER, null, m, "OVERRIDDEN", "Imported despite possible duplicate (row " + r.rowNumber + ")");
            }
            if (leads) createLead(me, r); else createCustomer(me, r);
            created++;
        }
        audit.log(me, "IMPORT", p.type, null, "Imported " + created + " " + p.type.toLowerCase() + "(s) from " + p.fileName,
                "Rows: " + p.rows.size() + ", created: " + created + ", skipped: " + skipped);
        return new ImportResult(created, skipped);
    }

    private void createLead(User me, ImportRow r) {
        Map<String, String> d = r.data;
        LeadForm f = new LeadForm();
        f.setLeadName(d.get("lead_name")); f.setCompany(d.get("company")); f.setEmail(d.get("email")); f.setPhone(d.get("phone"));
        f.setIndustry(d.get("industry")); f.setLocation(d.get("location")); f.setRequirement(d.get("requirement"));
        if (d.get("source") != null && !d.get("source").isBlank()) sources.findBySourceNameIgnoreCase(d.get("source")).ifPresent(s -> f.setSourceId(s.getId()));
        if (d.get("budget") != null && !d.get("budget").isBlank()) f.setBudget(new BigDecimal(d.get("budget").replace(",", "")));
        String pr = d.get("priority");
        f.setPriority(pr == null || pr.isBlank() ? Priority.MEDIUM : Priority.valueOf(pr.trim().toUpperCase(Locale.ROOT)));
        if (d.get("owner_email") != null && !d.get("owner_email").isBlank()) f.setOwnerId(resolveOwner(me, d.get("owner_email")).getId());
        leadService.create(me, f);
    }

    private void createCustomer(User me, ImportRow r) {
        Map<String, String> d = r.data;
        CustomerForm f = new CustomerForm();
        f.setCustomerName(d.get("customer_name")); f.setCompany(d.get("company")); f.setEmail(d.get("email")); f.setPhone(d.get("phone"));
        f.setIndustry(d.get("industry")); f.setAddress(d.get("address"));
        String st = d.get("status");
        f.setStatus(st == null || st.isBlank() ? CustomerStatus.NEW : CustomerStatus.valueOf(st.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_')));
        if (d.get("owner_email") != null && !d.get("owner_email").isBlank()) f.setOwnerId(resolveOwner(me, d.get("owner_email")).getId());
        customerService.create(me, f);
    }

    /** Downloadable row-level error report (CSV, formula-safe). */
    public byte[] errorReport(ImportPreview p) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        try (CSVPrinter pr = new CSVPrinter(new OutputStreamWriter(bos, StandardCharsets.UTF_8), CSVFormat.DEFAULT)) {
            List<String> head = new ArrayList<>(List.of("row", "status", "problem"));
            head.addAll(p.headers);
            pr.printRecord(head);
            for (ImportRow r : p.rows) {
                if (r.status.equals("OK")) continue;
                List<String> line = new ArrayList<>();
                line.add(String.valueOf(r.rowNumber));
                line.add(r.status);
                line.add(r.status.equals("ERROR") ? String.join("; ", r.errors) : r.duplicateInfo);
                for (String h : p.headers) line.add(com.salesflow.util.CsvSafe.cell(r.data.get(h)));
                pr.printRecord(line);
            }
            pr.flush();
        }
        return bos.toByteArray();
    }
}
