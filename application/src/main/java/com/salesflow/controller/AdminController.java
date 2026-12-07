package com.salesflow.controller;

import com.salesflow.dto.UserForm;
import com.salesflow.model.*;
import com.salesflow.repository.DuplicateReviewRepository;
import com.salesflow.repository.WorkflowEventRepository;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Administration: users, lookups, system settings, duplicate reviews, workflow history. */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {
    private final CurrentUser currentUser;
    private final UserService userService;
    private final AdminService admin;
    private final SettingsService settings;
    private final DuplicateReviewRepository duplicateReviews;
    private final WorkflowEventRepository workflowEvents;

    // ---------------------------------------------------------------- users
    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userService.all());
        return "admin/users";
    }

    private void userLookups(Model model) {
        model.addAttribute("roles", new String[]{Role.ADMIN, Role.MANAGER, Role.EXECUTIVE});
        model.addAttribute("managers", userService.managers());
    }

    @GetMapping("/users/new")
    public String newUser(Model model) {
        model.addAttribute("form", new UserForm());
        model.addAttribute("editing", false);
        userLookups(model);
        return "admin/user-form";
    }

    @PostMapping("/users/new")
    public String createUser(@Valid @ModelAttribute("form") UserForm form, BindingResult br, Model model, RedirectAttributes ra) {
        model.addAttribute("editing", false);
        if (!br.hasErrors()) {
            try {
                userService.save(currentUser.get(), null, form);
                ra.addFlashAttribute("success", "User created.");
                return "redirect:/admin/users";
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        userLookups(model);
        return "admin/user-form";
    }

    @GetMapping("/users/{id}/edit")
    public String editUser(@PathVariable Long id, Model model) {
        User u = userService.get(id);
        model.addAttribute("form", userService.toForm(u));
        model.addAttribute("u", u);
        model.addAttribute("editing", true);
        userLookups(model);
        return "admin/user-form";
    }

    @PostMapping("/users/{id}/edit")
    public String updateUser(@PathVariable Long id, @Valid @ModelAttribute("form") UserForm form, BindingResult br, Model model, RedirectAttributes ra) {
        model.addAttribute("editing", true);
        model.addAttribute("u", userService.get(id));
        if (!br.hasErrors()) {
            try {
                userService.save(currentUser.get(), id, form);
                ra.addFlashAttribute("success", "User updated.");
                return "redirect:/admin/users";
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        userLookups(model);
        return "admin/user-form";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id, RedirectAttributes ra) {
        try {
            userService.toggleActive(currentUser.get(), id);
            ra.addFlashAttribute("success", "User status changed.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/users";
    }

    // ------------------------------------------------------------- settings
    @GetMapping("/settings")
    public String settingsPage(Model model) {
        Map<String, String> s = new HashMap<>();
        for (String k : AdminService.ADMIN_KEYS) s.put(k, settings.get(k, ""));
        model.addAttribute("s", s);
        model.addAttribute("transitions", settings.get(SettingsService.LEAD_TRANSITIONS, "").replace(";", "\n"));
        model.addAttribute("sources", admin.allSources());
        model.addAttribute("industries", admin.lookups(LookupValue.INDUSTRY));
        model.addAttribute("taskTypes", admin.lookups(LookupValue.TASK_TYPE));
        model.addAttribute("lossReasons", admin.lookups(LookupValue.LOSS_REASON));
        model.addAttribute("statuses", LeadStatus.values());
        return "admin/settings";
    }

    @PostMapping("/settings")
    public String saveSettings(@RequestParam Map<String, String> values, RedirectAttributes ra) {
        try {
            admin.saveSettings(currentUser.get(), values, AdminService.ADMIN_KEYS);
            ra.addFlashAttribute("success", "Settings saved.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/settings";
    }

    @PostMapping("/settings/transitions")
    public String saveTransitions(@RequestParam String transitions, RedirectAttributes ra) {
        try {
            admin.saveLeadTransitions(currentUser.get(), transitions);
            ra.addFlashAttribute("success", "Lead status rules saved.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/settings";
    }

    @PostMapping("/lookups")
    public String addLookup(@RequestParam String category, @RequestParam String label, RedirectAttributes ra) {
        try {
            admin.addLookup(currentUser.get(), category, label);
            ra.addFlashAttribute("success", "Value added.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/settings";
    }

    @PostMapping("/lookups/{id}/toggle")
    public String toggleLookup(@PathVariable Long id, RedirectAttributes ra) {
        admin.toggleLookup(currentUser.get(), id);
        ra.addFlashAttribute("success", "Value updated.");
        return "redirect:/admin/settings";
    }

    @PostMapping("/sources")
    public String addSource(@RequestParam String name, RedirectAttributes ra) {
        try {
            admin.addSource(currentUser.get(), name);
            ra.addFlashAttribute("success", "Lead source added.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/admin/settings";
    }

    @PostMapping("/sources/{id}/toggle")
    public String toggleSource(@PathVariable Long id, RedirectAttributes ra) {
        admin.toggleSource(currentUser.get(), id);
        ra.addFlashAttribute("success", "Lead source updated.");
        return "redirect:/admin/settings";
    }

    // ----------------------------------------------------- review / history
    @GetMapping("/duplicates")
    public String duplicates(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", duplicateReviews.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), 20)));
        return "admin/duplicates";
    }

    @GetMapping("/workflow")
    public String workflow(Model model) {
        model.addAttribute("events", workflowEvents.findTop100ByOrderByEventTimeDesc());
        return "admin/workflow";
    }
}
