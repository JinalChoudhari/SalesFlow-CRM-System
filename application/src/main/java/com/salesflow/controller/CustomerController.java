package com.salesflow.controller;

import com.salesflow.dto.CustomerFilter;
import com.salesflow.dto.CustomerForm;
import com.salesflow.model.*;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import com.salesflow.util.Paging;
import com.salesflow.util.Web;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customers")
@RequiredArgsConstructor
public class CustomerController {
    private static final Set<String> SORTS = Set.of("createdAt", "customerName", "company", "status");

    private final CurrentUser currentUser;
    private final CustomerService customers;
    private final DuplicateService duplicates;
    private final AccessService access;
    private final AdminService admin;
    private final CommunicationService comms;
    private final TaskService taskService;
    private final AttachmentService attachments;
    private final QuotationService quotations;
    private final DealService dealService;
    private final LeadService leadService;
    private final ExportService export;
    private final AuditService audit;

    private void lookups(Model model, User me) {
        model.addAttribute("industries", admin.activeLookups(LookupValue.INDUSTRY));
        model.addAttribute("owners", access.assignableUsers(me));
        model.addAttribute("statuses", CustomerStatus.values());
    }

    @GetMapping
    public String list(@ModelAttribute("f") CustomerFilter f, @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) String sort,
                       @RequestParam(required = false) String dir, @RequestParam Map<String, String> all, Model model) {
        User me = currentUser.get();
        Page<Customer> p = customers.search(me, f, Paging.of(page, sort, dir, SORTS, "createdAt"));
        model.addAttribute("page", p);
        model.addAttribute("qs", Web.qs(all, "page"));
        model.addAttribute("exportQs", Web.qs(all, "page", "format"));
        model.addAttribute("sort", sort); model.addAttribute("dir", dir);
        lookups(model, me);
        return "customers/list";
    }

    @GetMapping("/export")
    public void export(@ModelAttribute CustomerFilter f, @RequestParam(defaultValue = "csv") String format, HttpServletResponse resp) throws IOException {
        User me = currentUser.get();
        List<Customer> list = customers.searchAll(me, f);
        audit.log(me, "EXPORT", "CUSTOMER", null, "Exported " + list.size() + " customers (" + format + ")");
        export.write(resp, "customers", format, export.customers(list));
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        User me = currentUser.get();
        CustomerForm f = new CustomerForm();
        if (me.isExecutive()) f.setOwnerId(me.getId());
        model.addAttribute("form", f);
        model.addAttribute("editing", false);
        lookups(model, me);
        return "customers/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") CustomerForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", false);
        if (br.hasErrors()) { lookups(model, me); return "customers/form"; }
        List<DuplicateService.Match> matches = duplicates.find(me, EntityType.CUSTOMER, null, form.getEmail(), form.getPhone(), form.getCompany(), form.getCustomerName());
        if (!matches.isEmpty() && (!form.isConfirmDuplicate() || form.getDuplicateReason() == null || form.getDuplicateReason().isBlank())) {
            model.addAttribute("matches", matches);
            if (form.isConfirmDuplicate()) br.rejectValue("duplicateReason", "required", "Enter a reason for creating a possible duplicate.");
            lookups(model, me);
            return "customers/form";
        }
        try {
            Customer c = customers.create(me, form);
            if (!matches.isEmpty()) duplicates.logReview(me, EntityType.CUSTOMER, c.getId(), matches, "OVERRIDDEN", form.getDuplicateReason());
            ra.addFlashAttribute("success", "Customer created.");
            return "redirect:/customers/" + c.getId();
        } catch (BusinessException e) {
            br.reject("business", e.getMessage());
            lookups(model, me);
            return "customers/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Customer c = customers.get(me, id);
        model.addAttribute("customer", c);
        model.addAttribute("timeline", comms.timeline(EntityType.CUSTOMER, id));
        model.addAttribute("tasks", taskService.forEntity(EntityType.CUSTOMER, id));
        model.addAttribute("attachments", attachments.forEntity(EntityType.CUSTOMER, id));
        model.addAttribute("deals", dealService.forCustomer(id));
        model.addAttribute("quotations", quotations.forCustomer(id));
        model.addAttribute("leads", leadService.forCustomer(id));
        model.addAttribute("entityType", "CUSTOMER");
        return "customers/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Customer c = customers.get(me, id);
        model.addAttribute("form", customers.toForm(c));
        model.addAttribute("customer", c);
        model.addAttribute("editing", true);
        lookups(model, me);
        return "customers/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CustomerForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", true);
        model.addAttribute("customer", customers.get(me, id));
        if (!br.hasErrors()) {
            try {
                customers.update(me, id, form);
                ra.addFlashAttribute("success", "Customer updated.");
                return "redirect:/customers/" + id;
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        lookups(model, me);
        return "customers/form";
    }

    @PostMapping("/reclassify")
    public String reclassify(RedirectAttributes ra) {
        User me = currentUser.get();
        access.requireManagerOrAdmin(me);
        int n = customers.reclassifyAll();
        audit.log(me, "CUSTOMER_RECLASSIFY", "CUSTOMER", null, "Re-evaluated customer segments; " + n + " changed");
        ra.addFlashAttribute("success", "Customer segments re-evaluated: " + n + " changed.");
        return "redirect:/customers";
    }
}
