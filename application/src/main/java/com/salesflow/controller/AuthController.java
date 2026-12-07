package com.salesflow.controller;

import com.salesflow.dto.PasswordForm;
import com.salesflow.dto.ProfileForm;
import com.salesflow.model.User;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.BusinessException;
import com.salesflow.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthController {
    private final CurrentUser currentUser;
    private final UserService userService;

    @GetMapping("/")
    public String root() { return "redirect:/dashboard"; }

    @GetMapping("/login")
    public String login() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.isAuthenticated() && !(a instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) return "redirect:/dashboard";
        return "login";
    }

    @GetMapping("/access-denied")
    public String denied() { return "error/403"; }

    @GetMapping("/profile")
    public String profile(Model model) {
        User me = currentUser.get();
        ProfileForm f = new ProfileForm();
        f.setFullName(me.getFullName()); f.setEmail(me.getEmail()); f.setPhone(me.getPhone());
        model.addAttribute("form", f);
        model.addAttribute("passwordForm", new PasswordForm());
        return "profile";
    }

    @PostMapping("/profile")
    public String saveProfile(@Valid @ModelAttribute("form") ProfileForm form, BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                userService.updateProfile(currentUser.get(), form);
                ra.addFlashAttribute("success", "Profile updated.");
                return "redirect:/profile";
            } catch (BusinessException e) { br.reject("business", e.getMessage()); }
        }
        model.addAttribute("passwordForm", new PasswordForm());
        return "profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@ModelAttribute PasswordForm passwordForm, RedirectAttributes ra) {
        try {
            userService.changePassword(currentUser.get(), passwordForm);
            ra.addFlashAttribute("success", "Password changed.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:/profile";
    }
}
