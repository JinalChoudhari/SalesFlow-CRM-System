package com.salesflow.controller;

import com.salesflow.model.User;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {
    private final CurrentUser currentUser;
    private final DashboardService dashboard;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        User me = currentUser.get();
        model.addAllAttributes(dashboard.build(me));
        return me.isAdmin() ? "dashboard/admin" : me.isManager() ? "dashboard/manager" : "dashboard/executive";
    }
}
