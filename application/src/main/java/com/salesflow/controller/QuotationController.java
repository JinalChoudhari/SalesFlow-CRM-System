package com.salesflow.controller;

import com.salesflow.dto.QuotationForm;
import com.salesflow.model.*;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import com.salesflow.util.FileNames;
import com.salesflow.util.Paging;
import com.salesflow.util.Web;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/quotations")
@RequiredArgsConstructor
public class QuotationController {
    private static final Set<String> SORTS = Set.of("createdAt", "quotationNumber", "grandTotal", "validUntil", "status", "issueDate");

    private final CurrentUser currentUser;
    private final QuotationService quotations;
    private final QuotationPdfService pdf;
    private final CustomerService customers;
    private final DealService deals;
    private final ProductService products;
    private final CommunicationService comms;
    private final AttachmentService attachments;
    private final ExportService export;
    private final AuditService audit;

    private void lookups(Model model, User me) {
        model.addAttribute("customers", customers.pickable(me));
        model.addAttribute("deals", deals.openDeals(me));
        model.addAttribute("products", products.activeProducts());
        model.addAttribute("extraProducts", java.util.List.of());
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, @RequestParam(required = false) QuotationStatus status, @RequestParam(required = false) Long customer,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) String sort, @RequestParam(required = false) String dir,
                       @RequestParam Map<String, String> all, Model model) {
        User me = currentUser.get();
        model.addAttribute("page", quotations.search(me, q, status, customer, from, to, Paging.of(page, sort, dir, SORTS, "createdAt")));
        model.addAttribute("qs", Web.qs(all, "page"));
        model.addAttribute("exportQs", Web.qs(all, "page", "format"));
        model.addAttribute("statuses", QuotationStatus.values());
        model.addAttribute("customers", customers.pickable(me));
        model.addAttribute("q", q); model.addAttribute("status", status); model.addAttribute("customer", customer);
        model.addAttribute("from", from); model.addAttribute("to", to);
        model.addAttribute("sort", sort); model.addAttribute("dir", dir);
        return "quotations/list";
    }

    @GetMapping("/export")
    public void export(@RequestParam(required = false) String q, @RequestParam(required = false) QuotationStatus status, @RequestParam(required = false) Long customer,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(defaultValue = "csv") String format, HttpServletResponse resp) throws IOException {
        User me = currentUser.get();
        List<Quotation> list = quotations.searchAll(me, q, status, customer, from, to);
        audit.log(me, "EXPORT", "QUOTATION", null, "Exported " + list.size() + " quotations (" + format + ")");
        export.write(resp, "quotations", format, export.quotations(list));
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long customerId, @RequestParam(required = false) Long dealId, Model model) {
        User me = currentUser.get();
        Long cid = customerId;
        if (dealId != null && cid == null) cid = deals.get(me, dealId).getCustomer().getId();
        model.addAttribute("form", quotations.blankForm(cid, dealId));
        model.addAttribute("editing", false);
        lookups(model, me);
        return "quotations/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") QuotationForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", false);
        if (!br.hasErrors()) {
            try {
                Quotation q = quotations.create(me, form);
                ra.addFlashAttribute("success", "Quotation " + q.getDisplayNumber() + " created.");
                return "redirect:/quotations/" + q.getId();
            } catch (BusinessException | ForbiddenException e) { br.reject("business", e.getMessage()); }
        }
        if (form.getLines().isEmpty()) form.getLines().add(new QuotationForm.LineForm());
        lookups(model, me);
        return "quotations/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Quotation q = quotations.get(me, id);
        model.addAttribute("q", q);
        model.addAttribute("nextStatuses", quotations.allowedNext(q.getStatus()));
        model.addAttribute("timeline", comms.timeline(EntityType.QUOTATION, id));
        model.addAttribute("attachments", attachments.forEntity(EntityType.QUOTATION, id));
        model.addAttribute("entityType", "QUOTATION");
        return "quotations/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Quotation q = quotations.get(me, id);
        if (q.getStatus() != QuotationStatus.DRAFT) {
            model.addAttribute("message", "Only draft quotations can be edited. Create a new version instead.");
            return "error/4xx";
        }
        model.addAttribute("form", quotations.toForm(q));
        model.addAttribute("quotation", q);
        model.addAttribute("editing", true);
        lookups(model, me);
        model.addAttribute("extraProducts", inactiveOn(q));
        return "quotations/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") QuotationForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", true);
        Quotation current = quotations.get(me, id);
        model.addAttribute("quotation", current);
        if (!br.hasErrors()) {
            try {
                quotations.update(me, id, form);
                ra.addFlashAttribute("success", "Quotation saved.");
                return "redirect:/quotations/" + id;
            } catch (BusinessException | ForbiddenException e) { br.reject("business", e.getMessage()); }
        }
        if (form.getLines().isEmpty()) form.getLines().add(new QuotationForm.LineForm());
        lookups(model, me);
        model.addAttribute("extraProducts", inactiveOn(current));
        return "quotations/form";
    }

    private static List<Product> inactiveOn(Quotation q) {
        return q.getItems().stream().map(QuotationItem::getProduct).filter(p -> p != null && !p.isActive()).distinct().toList();
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam QuotationStatus status, RedirectAttributes ra) {
        try {
            quotations.changeStatus(currentUser.get(), id, status);
            ra.addFlashAttribute("success", "Quotation marked " + status.getLabel() + ".");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/quotations/" + id;
    }

    @PostMapping("/{id}/revise")
    public String revise(@PathVariable Long id, RedirectAttributes ra) {
        Quotation q = quotations.revise(currentUser.get(), id);
        ra.addFlashAttribute("success", "Version " + q.getVersion() + " created. Review and edit it before sending.");
        return "redirect:/quotations/" + q.getId() + "/edit";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            quotations.delete(currentUser.get(), id);
            ra.addFlashAttribute("success", "Draft quotation deleted.");
            return "redirect:/quotations";
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/quotations/" + id;
        }
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        Quotation q = quotations.get(currentUser.get(), id);
        byte[] bytes = pdf.render(q);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + FileNames.headerSafe("Quotation-" + q.getDisplayNumber().replace(' ', '-')) + ".pdf\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(bytes);
    }
}
