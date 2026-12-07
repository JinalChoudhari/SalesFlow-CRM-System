package com.salesflow.controller;

import com.salesflow.dto.TaskFilter;
import com.salesflow.dto.TaskForm;
import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import com.salesflow.util.Paging;
import com.salesflow.util.Web;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {
    private static final Set<String> SORTS = Set.of("dueAt", "title", "priority", "status", "createdAt");

    private final CurrentUser currentUser;
    private final TaskService tasks;
    private final AccessService access;
    private final AdminService admin;
    private final LeadRepository leadRepo;
    private final CustomerRepository customerRepo;
    private final DealRepository dealRepo;

    private void lookups(Model model, User me) {
        model.addAttribute("types", admin.activeLookups(LookupValue.TASK_TYPE));
        model.addAttribute("owners", access.assignableUsers(me));
        model.addAttribute("priorities", Priority.values());
    }

    /** Human-readable name of the record an activity is linked to (null when not accessible). */
    private String relatedLabel(User me, EntityType type, Long id) {
        if (type == null || id == null || !access.canAccess(me, type, id)) return null;
        return switch (type) {
            case LEAD -> leadRepo.findById(id).map(l -> "Lead: " + l.getLeadName()).orElse(null);
            case CUSTOMER -> customerRepo.findById(id).map(c -> "Customer: " + c.getCustomerName()).orElse(null);
            case DEAL -> dealRepo.findById(id).map(d -> "Deal: " + d.getTitle()).orElse(null);
            default -> null;
        };
    }

    @GetMapping
    public String list(@ModelAttribute("f") TaskFilter f, @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) String sort,
                       @RequestParam(required = false) String dir, @RequestParam Map<String, String> all, Model model) {
        User me = currentUser.get();
        Page<Task> p = tasks.search(me, f, Paging.of(page, sort == null ? "dueAt" : sort, sort == null ? "asc" : dir, SORTS, "dueAt"));
        model.addAttribute("page", p);
        model.addAttribute("qs", Web.qs(all, "page"));
        model.addAttribute("statuses", TaskStatus.values());
        model.addAttribute("sort", sort); model.addAttribute("dir", dir);
        lookups(model, me);
        return "tasks/list";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) EntityType type, @RequestParam(required = false) Long id, Model model) {
        User me = currentUser.get();
        TaskForm f = new TaskForm();
        f.setRelatedEntityType(type); f.setRelatedEntityId(id);
        f.setAssignedToId(me.getId());
        f.setDueAt(LocalDate.now().plusDays(1).atTime(10, 0));
        model.addAttribute("form", f);
        model.addAttribute("relatedLabel", relatedLabel(me, type, id));
        model.addAttribute("editing", false);
        lookups(model, me);
        return "tasks/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") TaskForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        model.addAttribute("editing", false);
        if (!br.hasErrors()) {
            try {
                Task t = tasks.create(me, form);
                ra.addFlashAttribute("success", "Activity scheduled.");
                return t.getRelatedEntityType() != null ? "redirect:" + t.getRelatedEntityType().url(t.getRelatedEntityId()) : "redirect:/tasks/" + t.getId();
            } catch (BusinessException | ForbiddenException e) { br.reject("business", e.getMessage()); }
        }
        model.addAttribute("relatedLabel", relatedLabel(me, form.getRelatedEntityType(), form.getRelatedEntityId()));
        lookups(model, me);
        return "tasks/form";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Task t = tasks.get(me, id);
        model.addAttribute("task", t);
        model.addAttribute("relatedLabel", relatedLabel(me, t.getRelatedEntityType(), t.getRelatedEntityId()));
        model.addAttribute("relatedUrl", t.getRelatedEntityType() == null ? null : t.getRelatedEntityType().url(t.getRelatedEntityId()));
        return "tasks/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User me = currentUser.get();
        Task t = tasks.get(me, id);
        model.addAttribute("form", tasks.toForm(t));
        model.addAttribute("task", t);
        model.addAttribute("relatedLabel", relatedLabel(me, t.getRelatedEntityType(), t.getRelatedEntityId()));
        model.addAttribute("editing", true);
        lookups(model, me);
        return "tasks/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") TaskForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        Task t = tasks.get(me, id);
        model.addAttribute("editing", true);
        model.addAttribute("task", t);
        if (!br.hasErrors()) {
            try {
                tasks.update(me, id, form);
                ra.addFlashAttribute("success", "Activity updated.");
                return "redirect:/tasks/" + id;
            } catch (BusinessException | ForbiddenException e) { br.reject("business", e.getMessage()); }
        }
        model.addAttribute("relatedLabel", relatedLabel(me, t.getRelatedEntityType(), t.getRelatedEntityId()));
        lookups(model, me);
        return "tasks/form";
    }

    @PostMapping("/{id}/complete")
    public String complete(@PathVariable Long id, @RequestParam(required = false) String outcome, @RequestParam(required = false) String back, RedirectAttributes ra) {
        try {
            tasks.complete(currentUser.get(), id, outcome);
            ra.addFlashAttribute("success", "Activity marked complete.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:" + ("list".equals(back) ? "/tasks" : "dashboard".equals(back) ? "/dashboard" : "/tasks/" + id);
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam TaskStatus status, RedirectAttributes ra) {
        try {
            tasks.setStatus(currentUser.get(), id, status);
            ra.addFlashAttribute("success", "Status updated.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/tasks/" + id;
    }

    @GetMapping("/calendar")
    public String calendar(Model model) { return "tasks/calendar"; }

    @GetMapping("/calendar/events")
    @ResponseBody
    public List<TaskService.CalendarEvent> events(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return tasks.calendar(currentUser.get(), start.atStartOfDay(), end.plusDays(1).atStartOfDay());
    }
}
