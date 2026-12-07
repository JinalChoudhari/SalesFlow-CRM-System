package com.salesflow.controller;

import com.salesflow.dto.DealFilter;
import com.salesflow.dto.DealForm;
import com.salesflow.model.*;
import com.salesflow.repository.AssignmentHistoryRepository;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import com.salesflow.util.Paging;
import com.salesflow.util.Web;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.math.BigDecimal;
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
@RequestMapping("/deals")
@RequiredArgsConstructor
public class DealController {
    private static final Set<String> SORTS = Set.of("createdAt", "title", "amount", "expectedCloseDate", "probability", "stage");

    private final CurrentUser currentUser;
    private final DealService deals;
    private final CustomerService customers;
    private final AccessService access;
    private final AdminService admin;
    private final PipelineService pipeline;
    private final CommunicationService comms;
    private final TaskService taskService;
    private final AttachmentService attachments;
    private final QuotationService quotations;
    private final ExportService export;
    private final AuditService audit;
    private final AssignmentHistoryRepository assignmentHistory;

    private void lookups(Model model, User me) {
        model.addAttribute("customers", customers.pickable(me));
        model.addAttribute("owners", access.assignableUsers(me));
        model.addAttribute("stages", pipeline.active());
        model.addAttribute("sources", admin.activeSources());
    }

    @GetMapping
    public String list(@ModelAttribute("f") DealFilter f, @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) String sort,
                       @RequestParam(required = false) String dir, @RequestParam Map<String, String> all, Model model) {
        User me = currentUser.get();
        Page<Deal> p = deals.search(me, f, Paging.of(page, sort, dir, SORTS, "createdAt"));
        model.addAttribute("page", p);
        model.addAttribute("qs", Web.qs(all, "page"));
        model.addAttribute("exportQs", Web.qs(all, "page", "format"));
        model.addAttribute("stages", pipeline.active());
        model.addAttribute("owners", access.assignableUsers(me));
        model.addAttribute("sort", sort); model.addAttribute("dir", dir);
        return "deals/list";
    }

    @GetMapping("/board")
    public String board(Model model) {
        User me = currentUser.get();
        model.addAttribute("board", deals.board(me));
        model.addAttribute("inactivityDays", deals.inactivityDays());
        return "deals/board";
    }

    @GetMapping("/export")
    public void export(@ModelAttribute DealFilter f, @RequestParam(defaultValue = "csv") String format, HttpServletResponse resp) throws IOException {
        User me = currentUser.get();
        List<Deal> list = deals.searchAll(me, f);
        audit.log(me, "EXPORT", "DEAL", null, "Exported " + list.size() + " deals (" + format + ")");
        export.write(resp, "deals", format, export.deals(list));
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long customerId, Model model) {
        User me = currentUser.get();
        DealForm f = new DealForm();
        f.setCustomerId(customerId);
        f.setOwnerId(me.getId());
        f.setAmount(BigDecimal.ZERO);
        model.addAttribute("form", f);
        model.addAttribute("editing", false);
        lookups(model, me);
        return "deals/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") DealForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", false);
        if (!br.hasErrors()) {
            try {
                Deal d = deals.create(me, form);
                ra.addFlashAttribute("success", "Deal created.");
                return "redirect:/deals/" + d.getId();
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        lookups(model, me);
        return "deals/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Deal d = deals.get(me, id);
        List<Quotation> qs = quotations.forDeal(id);
        boolean open = pipeline.isOpen(d.getStage());
        model.addAttribute("deal", d);
        model.addAttribute("open", open);
        model.addAttribute("timeline", comms.timeline(EntityType.DEAL, id));
        model.addAttribute("tasks", taskService.forEntity(EntityType.DEAL, id));
        model.addAttribute("attachments", attachments.forEntity(EntityType.DEAL, id));
        model.addAttribute("quotations", qs);
        model.addAttribute("acceptedQuotation", open && qs.stream().anyMatch(q -> q.getStatus() == QuotationStatus.ACCEPTED));
        model.addAttribute("stageHistory", deals.stageHistory(id));
        model.addAttribute("assignments", assignmentHistory.findByEntityTypeAndEntityIdOrderByAssignedAtDesc(EntityType.DEAL, id));
        model.addAttribute("stages", pipeline.active());
        model.addAttribute("lossReasons", admin.activeLookups(LookupValue.LOSS_REASON));
        model.addAttribute("owners", access.assignableUsers(me));
        model.addAttribute("canReopen", me.isManagerOrAdmin());
        model.addAttribute("entityType", "DEAL");
        return "deals/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Deal d = deals.get(me, id);
        model.addAttribute("form", deals.toForm(d));
        model.addAttribute("deal", d);
        model.addAttribute("editing", true);
        model.addAttribute("closed", !pipeline.isOpen(d.getStage()));
        lookups(model, me);
        return "deals/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") DealForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        Deal d = deals.get(me, id);
        model.addAttribute("editing", true);
        model.addAttribute("deal", d);
        model.addAttribute("closed", !pipeline.isOpen(d.getStage()));
        if (!br.hasErrors()) {
            try {
                deals.update(me, id, form);
                ra.addFlashAttribute("success", "Deal updated.");
                return "redirect:/deals/" + id;
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        lookups(model, me);
        return "deals/form";
    }

    @PostMapping("/{id}/stage")
    public String stage(@PathVariable Long id, @RequestParam String stage, @RequestParam(required = false) String reason,
                        @RequestParam(required = false) BigDecimal finalValue, RedirectAttributes ra) {
        try {
            deals.changeStage(currentUser.get(), id, stage, reason, finalValue);
            ra.addFlashAttribute("success", "Deal moved to " + stage + ".");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/deals/" + id;
    }

    @PostMapping("/{id}/assign")
    public String assign(@PathVariable Long id, @RequestParam(required = false) Long ownerId, RedirectAttributes ra) {
        try {
            deals.reassign(currentUser.get(), id, ownerId);
            ra.addFlashAttribute("success", "Deal reassigned.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/deals/" + id;
    }
}
