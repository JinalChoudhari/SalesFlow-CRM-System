package com.salesflow.controller;

import com.salesflow.dto.LeadFilter;
import com.salesflow.dto.LeadForm;
import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import com.salesflow.util.Paging;
import com.salesflow.util.Web;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/leads")
@RequiredArgsConstructor
public class LeadController {
    private static final Set<String> SORTS = Set.of("createdAt", "leadName", "company", "status", "priority", "budget");

    private final CurrentUser currentUser;
    private final LeadService leads;
    private final DuplicateService duplicates;
    private final AccessService access;
    private final AdminService admin;
    private final CommunicationService comms;
    private final TaskService taskService;
    private final AttachmentService attachments;
    private final QuotationService quotations;
    private final DealService dealService;
    private final CustomerService customerService;
    private final ExportService export;
    private final AuditService audit;
    private final AssignmentHistoryRepository assignmentHistory;
    private final LeadRepository leadRepo;

    private void lookups(Model model, User me) {
        model.addAttribute("sources", admin.activeSources());
        model.addAttribute("industries", admin.activeLookups(LookupValue.INDUSTRY));
        model.addAttribute("owners", access.assignableUsers(me));
        model.addAttribute("priorities", Priority.values());
    }

    @GetMapping
    public String list(@ModelAttribute("f") LeadFilter f, @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) String sort,
                       @RequestParam(required = false) String dir, @RequestParam Map<String, String> all, Model model) {
        User me = currentUser.get();
        Page<Lead> p = leads.search(me, f, Paging.of(page, sort, dir, SORTS, "createdAt"));
        model.addAttribute("page", p);
        model.addAttribute("qs", Web.qs(all, "page"));
        model.addAttribute("exportQs", Web.qs(all, "page", "format"));
        model.addAttribute("statuses", LeadStatus.values());
        model.addAttribute("sort", sort); model.addAttribute("dir", dir);
        lookups(model, me);
        return "leads/list";
    }

    @GetMapping("/export")
    public void export(@ModelAttribute LeadFilter f, @RequestParam(defaultValue = "csv") String format, HttpServletResponse resp) throws IOException {
        User me = currentUser.get();
        List<Lead> list = leads.searchAll(me, f);
        audit.log(me, "EXPORT", "LEAD", null, "Exported " + list.size() + " leads (" + format + ")");
        export.write(resp, "leads", format, export.leads(list));
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        LeadForm f = new LeadForm();
        User me = currentUser.get();
        if (me.isExecutive()) f.setOwnerId(me.getId());
        model.addAttribute("form", f);
        model.addAttribute("editing", false);
        lookups(model, me);
        return "leads/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") LeadForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", false);
        if (br.hasErrors()) { lookups(model, me); return "leads/form"; }
        List<DuplicateService.Match> matches = duplicates.find(me, EntityType.LEAD, null, form.getEmail(), form.getPhone(), form.getCompany(), form.getLeadName());
        if (!matches.isEmpty()) {
            if (!form.isConfirmDuplicate() || form.getDuplicateReason() == null || form.getDuplicateReason().isBlank()) {
                model.addAttribute("matches", matches);
                if (form.isConfirmDuplicate()) br.rejectValue("duplicateReason", "required", "Enter a reason for creating a possible duplicate.");
                lookups(model, me);
                return "leads/form";
            }
        }
        try {
            Lead l = leads.create(me, form);
            if (!matches.isEmpty()) duplicates.logReview(me, EntityType.LEAD, l.getId(), matches, "OVERRIDDEN", form.getDuplicateReason());
            ra.addFlashAttribute("success", "Lead created.");
            return "redirect:/leads/" + l.getId();
        } catch (BusinessException e) {
            br.reject("business", e.getMessage());
            lookups(model, me);
            return "leads/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Lead l = leads.get(me, id);
        model.addAttribute("lead", l);
        model.addAttribute("timeline", comms.timeline(EntityType.LEAD, id));
        model.addAttribute("tasks", taskService.forEntity(EntityType.LEAD, id));
        model.addAttribute("attachments", attachments.forEntity(EntityType.LEAD, id));
        model.addAttribute("assignments", assignmentHistory.findByEntityTypeAndEntityIdOrderByAssignedAtDesc(EntityType.LEAD, id));
        model.addAttribute("nextStatuses", leads.allowedNext(l.getStatus()));
        model.addAttribute("canConvert", l.getStatus() == LeadStatus.QUALIFIED || l.getStatus() == LeadStatus.PROPOSAL_NEGOTIATION);
        model.addAttribute("owners", access.assignableUsers(me));
        model.addAttribute("deals", dealService.forCustomer(l.getConvertedCustomer() == null ? -1L : l.getConvertedCustomer().getId()));
        model.addAttribute("quotations", l.getConvertedCustomer() == null ? List.of() : quotations.forCustomer(l.getConvertedCustomer().getId()));
        model.addAttribute("entityType", "LEAD");
        return "leads/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Lead l = leads.get(me, id);
        model.addAttribute("form", leads.toForm(l));
        model.addAttribute("lead", l);
        model.addAttribute("editing", true);
        lookups(model, me);
        return "leads/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") LeadForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", true);
        model.addAttribute("lead", leads.get(me, id));
        if (!br.hasErrors()) {
            try {
                leads.update(me, id, form);
                ra.addFlashAttribute("success", "Lead updated.");
                return "redirect:/leads/" + id;
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        lookups(model, me);
        return "leads/form";
    }

    @PostMapping("/{id}/assign")
    public String assign(@PathVariable Long id, @RequestParam(required = false) Long ownerId, RedirectAttributes ra) {
        try {
            leads.assign(currentUser.get(), id, ownerId);
            ra.addFlashAttribute("success", "Lead assigned.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/leads/" + id;
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam LeadStatus status, @RequestParam(required = false) String note, RedirectAttributes ra) {
        try {
            leads.changeStatus(currentUser.get(), id, status, note);
            ra.addFlashAttribute("success", "Status updated.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/leads/" + id;
    }

    @GetMapping("/{id}/convert")
    public String convertForm(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Lead l = leads.get(me, id);
        model.addAttribute("lead", l);
        model.addAttribute("matches", duplicates.find(me, EntityType.LEAD, id, l.getEmail(), l.getPhone(), l.getCompany(), l.getLeadName()).stream()
                .filter(m -> m.type() == EntityType.CUSTOMER).toList());
        model.addAttribute("defaultTitle", "Deal - " + (l.getCompany() != null ? l.getCompany() : l.getLeadName()));
        return "leads/convert";
    }

    @PostMapping("/{id}/convert")
    public String convert(@PathVariable Long id, @RequestParam(required = false) Long existingCustomerId, @RequestParam(defaultValue = "false") boolean createDeal,
                          @RequestParam(required = false) String dealTitle, @RequestParam(required = false) BigDecimal amount,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedClose, RedirectAttributes ra) {
        try {
            LeadService.ConvertResult r = leads.convert(currentUser.get(), id, existingCustomerId, createDeal, dealTitle, amount, expectedClose);
            ra.addFlashAttribute("success", "Lead converted to customer" + (r.deal() != null ? " and a deal was created." : "."));
            return r.deal() != null ? "redirect:/deals/" + r.deal().getId() : "redirect:/customers/" + r.customer().getId();
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/leads/" + id + "/convert";
        }
    }
}
