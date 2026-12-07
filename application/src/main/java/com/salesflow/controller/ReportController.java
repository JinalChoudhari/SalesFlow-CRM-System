package com.salesflow.controller;

import com.salesflow.model.User;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import com.salesflow.util.Periods;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
public class ReportController {
    private final CurrentUser currentUser;
    private final ReportService reports;
    private final ReportPdfService reportPdf;
    private final ExportService export;
    private final ForecastService forecastService;
    private final AuditService audit;

    @GetMapping("/reports")
    public String index(Model model) {
        model.addAttribute("reports", ReportService.REPORTS);
        return "reports/index";
    }

    private static LocalDate[] range(LocalDate from, LocalDate to) {
        LocalDate t = LocalDate.now();
        LocalDate f = from != null ? from : t.withDayOfYear(1);
        LocalDate e = to != null ? to : t;
        if (e.isBefore(f)) { LocalDate x = f; f = e; e = x; }
        return new LocalDate[]{f, e};
    }

    @GetMapping("/reports/{key}")
    public String view(@PathVariable String key, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        if ("forecast".equals(key)) return "redirect:/forecast" + (from != null && to != null ? "?from=" + from + "&to=" + to : "");
        LocalDate[] r = range(from, to);
        model.addAttribute("report", reports.build(currentUser.get(), key, r[0], r[1]));
        model.addAttribute("from", r[0]); model.addAttribute("to", r[1]);
        return "reports/view";
    }

    @GetMapping("/reports/{key}/export")
    public void exportReport(@PathVariable String key, @RequestParam(defaultValue = "csv") String format,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, HttpServletResponse resp) throws IOException {
        User me = currentUser.get();
        LocalDate[] r = "forecast".equals(key) ? new LocalDate[]{from != null ? from : Periods.quarterStart(LocalDate.now()), to != null ? to : Periods.quarterEnd(LocalDate.now())} : range(from, to);
        ReportService.ReportData d = reports.build(me, key, r[0], r[1]);
        audit.log(me, "EXPORT", "REPORT", null, "Exported " + d.title() + " (" + format + ")");
        if ("pdf".equalsIgnoreCase(format)) {
            resp.setContentType(MediaType.APPLICATION_PDF_VALUE);
            resp.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + key + "-report.pdf\"");
            resp.setHeader("X-Content-Type-Options", "nosniff");
            resp.getOutputStream().write(reportPdf.render(d));
            return;
        }
        export.write(resp, key + "_report", format, reports.toTable(d));
    }

    @GetMapping("/forecast")
    public String forecast(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                           @RequestParam(required = false) String period, Model model) {
        LocalDate today = LocalDate.now();
        LocalDate f = from, t = to;
        if ("month".equals(period)) { f = Periods.monthStart(today); t = Periods.monthEnd(today); }
        else if ("nextmonth".equals(period)) { f = Periods.monthStart(today.plusMonths(1)); t = Periods.monthEnd(today.plusMonths(1)); }
        else if ("quarter".equals(period) || f == null || t == null) { f = Periods.quarterStart(today); t = Periods.quarterEnd(today); }
        if (t.isBefore(f)) { LocalDate x = f; f = t; t = x; }
        model.addAttribute("fc", forecastService.build(currentUser.get(), f, t));
        model.addAttribute("method", ForecastService.METHOD);
        model.addAttribute("from", f); model.addAttribute("to", t);
        return "forecast/view";
    }
}
