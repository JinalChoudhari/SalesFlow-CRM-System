package com.salesflow.config;

import com.salesflow.model.User;
import com.salesflow.repository.NotificationRepository;
import com.salesflow.security.CurrentUser;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Adds the signed-in user and notification summary to every view model. */
@ControllerAdvice
public class GlobalModelAdvice {
    private final CurrentUser currentUser;
    private final NotificationRepository notifications;

    public GlobalModelAdvice(CurrentUser currentUser, NotificationRepository notifications) {
        this.currentUser = currentUser;
        this.notifications = notifications;
    }

    /** Trims all submitted strings; blank becomes null. */
    @InitBinder
    public void trim(WebDataBinder binder) { binder.registerCustomEditor(String.class, new StringTrimmerEditor(true)); }

    private static final java.util.Map<String, String[]> NAV = java.util.Map.ofEntries(
            java.util.Map.entry("dashboard", new String[]{"Dashboard", "/dashboard"}), java.util.Map.entry("leads", new String[]{"Leads", "/leads"}),
            java.util.Map.entry("customers", new String[]{"Customers", "/customers"}), java.util.Map.entry("deals", new String[]{"Deals / Pipeline", "/deals"}),
            java.util.Map.entry("tasks", new String[]{"Tasks & Follow-ups", "/tasks"}), java.util.Map.entry("calendar", new String[]{"Calendar", "/tasks/calendar"}),
            java.util.Map.entry("products", new String[]{"Products", "/products"}), java.util.Map.entry("quotations", new String[]{"Quotations", "/quotations"}),
            java.util.Map.entry("documents", new String[]{"Documents", "/documents"}), java.util.Map.entry("reports", new String[]{"Reports", "/reports"}),
            java.util.Map.entry("forecast", new String[]{"Forecast", "/forecast"}), java.util.Map.entry("notifications", new String[]{"Notifications", "/notifications"}),
            java.util.Map.entry("team", new String[]{"Team", "/team"}), java.util.Map.entry("import", new String[]{"Import", "/import"}),
            java.util.Map.entry("users", new String[]{"Users", "/admin/users"}), java.util.Map.entry("settings", new String[]{"Settings", "/admin/settings"}),
            java.util.Map.entry("audit", new String[]{"Audit log", "/audit"}), java.util.Map.entry("search", new String[]{"Search", "/search"}),
            java.util.Map.entry("profile", new String[]{"My profile", "/profile"}));

    @ModelAttribute("nav")
    public java.util.Map<String, String[]> nav() { return NAV; }

    @ModelAttribute("me")
    public User me() { return currentUser.getOrNull(); }

    @ModelAttribute("unreadCount")
    public Long unreadCount() {
        User u = currentUser.getOrNull();
        return u == null ? 0L : notifications.countByUserIdAndReadFalse(u.getId());
    }

    @ModelAttribute("recentNotifications")
    public java.util.List<com.salesflow.model.Notification> recent() {
        User u = currentUser.getOrNull();
        return u == null ? java.util.List.of() : notifications.findTop5ByUserIdOrderByCreatedAtDesc(u.getId());
    }
}
