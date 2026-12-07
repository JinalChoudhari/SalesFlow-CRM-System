package com.salesflow.controller;

import com.salesflow.dto.TargetForm;
import com.salesflow.model.*;
import com.salesflow.repository.Sql;
import com.salesflow.repository.StatsRepository;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import com.salesflow.util.Periods;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Team overview, targets and workflow/stage configuration (managers and admins). */
@Controller
@RequestMapping("/team")
@RequiredArgsConstructor
public class TeamController {
    private final CurrentUser currentUser;
    private final AccessService access;
    private final StatsRepository stats;
    private final TargetService targets;
    private final UserService userService;
    private final AdminService admin;
    private final PipelineService pipeline;
    private final SettingsService settings;

    @GetMapping
    public String index(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to, Model model) {
        User me = currentUser.get();
        LocalDate f = from != null ? from : Periods.monthStart(LocalDate.now());
        LocalDate t = to != null ? to : Periods.monthEnd(LocalDate.now());
        if (t.isBefore(f)) { LocalDate x = f; f = t; t = x; }
        model.addAttribute("performance", stats.rows(Sql.EXEC_PERFORMANCE, access.scope(me), f, t));
        model.addAttribute("progress", targets.progress(me, f, t));
        model.addAttribute("from", f); model.addAttribute("to", t);
        return "team/index";
    }

    private void targetLookups(Model model, User me) {
        model.addAttribute("people", access.assignableUsers(me));
        model.addAttribute("teams", me.isAdmin() ? userService.managers() : List.of(me));
    }

    @GetMapping("/targets")
    public String targetList(Model model) {
        User me = currentUser.get();
        model.addAttribute("progress", targets.allProgress(me));
        model.addAttribute("form", new TargetForm());
        targetLookups(model, me);
        return "team/targets";
    }

    @PostMapping("/targets")
    public String createTarget(@Valid @ModelAttribute("form") TargetForm form, BindingResult br, Model model, RedirectAttributes ra) {
        User me = currentUser.get();
        if (!br.hasErrors()) {
            try {
                targets.create(me, form);
                ra.addFlashAttribute("success", "Target saved.");
                return "redirect:/team/targets";
            } catch (BusinessException | ForbiddenException e) { br.reject("business", e.getMessage()); }
        }
        model.addAttribute("progress", targets.allProgress(me));
        targetLookups(model, me);
        return "team/targets";
    }

    @PostMapping("/targets/{id}/delete")
    public String deleteTarget(@PathVariable Long id, RedirectAttributes ra) {
        targets.delete(currentUser.get(), id);
        ra.addFlashAttribute("success", "Target removed.");
        return "redirect:/team/targets";
    }

    @GetMapping("/settings")
    public String settingsPage(Model model) {
        model.addAttribute("stages", pipeline.all());
        model.addAttribute("s", Map.of(
                "reminder.intervals", settings.get("reminder.intervals", "1440,60"),
                "reminder.overdue_manager_delay_hours", settings.get("reminder.overdue_manager_delay_hours", "24"),
                "deal.inactivity_days", settings.get("deal.inactivity_days", "14")));
        return "team/settings";
    }

    @PostMapping("/settings")
    public String saveSettings(@RequestParam Map<String, String> values, RedirectAttributes ra) {
        try {
            admin.saveSettings(currentUser.get(), values, AdminService.WORKFLOW_KEYS);
            ra.addFlashAttribute("success", "Workflow settings saved.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/team/settings";
    }

    @PostMapping("/stages/{id}")
    public String updateStage(@PathVariable Long id, @RequestParam int probability, @RequestParam int position, @RequestParam(defaultValue = "false") boolean active, RedirectAttributes ra) {
        try {
            admin.updateStage(currentUser.get(), id, probability, position, active);
            ra.addFlashAttribute("success", "Stage updated.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/team/settings";
    }

    @PostMapping("/stages")
    public String addStage(@RequestParam String name, @RequestParam int probability, @RequestParam int position, RedirectAttributes ra) {
        try {
            admin.addStage(currentUser.get(), name, probability, position);
            ra.addFlashAttribute("success", "Stage added.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/team/settings";
    }
}
