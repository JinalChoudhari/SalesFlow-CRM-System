package com.salesflow.controller;

import com.salesflow.security.CurrentUser;
import com.salesflow.service.BusinessException;
import com.salesflow.service.ExportService;
import com.salesflow.service.ImportService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Excel/CSV import with preview, validation summary and duplicate review (managers and admins). */
@Controller
@RequestMapping("/import")
@RequiredArgsConstructor
public class ImportController {
    private static final String KEY = "importPreview";
    private final CurrentUser currentUser;
    private final ImportService imports;
    private final ExportService export;

    @GetMapping
    public String index() { return "import/index"; }

    @PostMapping("/preview")
    public String preview(@RequestParam String type, @RequestParam("file") MultipartFile file, HttpSession session, RedirectAttributes ra) {
        try {
            session.setAttribute(KEY, imports.preview(currentUser.get(), type, file));
            return "redirect:/import/preview";
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/import";
        }
    }

    @GetMapping("/preview")
    public String showPreview(HttpSession session, Model model) {
        Object p = session.getAttribute(KEY);
        if (!(p instanceof ImportService.ImportPreview preview)) return "redirect:/import";
        model.addAttribute("preview", preview);
        return "import/preview";
    }

    @PostMapping("/commit")
    public String commit(@RequestParam(defaultValue = "false") boolean includeDuplicates, HttpSession session, RedirectAttributes ra) {
        Object p = session.getAttribute(KEY);
        if (!(p instanceof ImportService.ImportPreview preview)) return "redirect:/import";
        try {
            ImportService.ImportResult r = imports.commit(currentUser.get(), preview, includeDuplicates);
            session.removeAttribute(KEY);
            ra.addFlashAttribute("success", "Import complete: " + r.created() + " created, " + r.skipped() + " skipped.");
            return "redirect:" + ("LEAD".equals(preview.type) ? "/leads" : "/customers");
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/import/preview";
        }
    }

    @PostMapping("/cancel")
    public String cancel(HttpSession session) {
        session.removeAttribute(KEY);
        return "redirect:/import";
    }

    @GetMapping("/template")
    public void template(@RequestParam String type, @RequestParam(defaultValue = "csv") String format, HttpServletResponse resp) throws IOException {
        boolean lead = "lead".equalsIgnoreCase(type);
        export.write(resp, lead ? "lead_import_template" : "customer_import_template", format, lead ? ExportService.LEAD_TEMPLATE : ExportService.CUSTOMER_TEMPLATE);
    }

    @GetMapping("/errors")
    public void errors(HttpSession session, HttpServletResponse resp) throws IOException {
        Object p = session.getAttribute(KEY);
        if (!(p instanceof ImportService.ImportPreview preview)) { resp.sendRedirect("/import"); return; }
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"import_problems.csv\"");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.getOutputStream().write(imports.errorReport(preview));
    }
}
