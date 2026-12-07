package com.salesflow.controller;

import com.salesflow.model.AuditLog;
import com.salesflow.model.User;
import com.salesflow.repository.AuditLogRepository;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.ForbiddenException;
import com.salesflow.service.UserService;
import com.salesflow.util.Web;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Read-only audit trail, restricted to admins and specifically authorised managers. */
@Controller
@RequiredArgsConstructor
public class AuditController {
    private final CurrentUser currentUser;
    private final AuditLogRepository audit;
    private final UserService userService;

    @GetMapping("/audit")
    public String view(@RequestParam(required = false) Long actor, @RequestParam(required = false) String entityType, @RequestParam(required = false) String action,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(defaultValue = "0") int page, @RequestParam Map<String, String> all, Model model) {
        User me = currentUser.get();
        if (!(me.isAdmin() || (me.isManager() && me.isAuditAccess()))) throw new ForbiddenException("Audit logs are restricted to administrators and authorised managers.");
        Specification<AuditLog> s = (r, q, cb) -> cb.conjunction();
        if (actor != null) s = s.and((r, q, cb) -> cb.equal(r.get("actor").get("id"), actor));
        if (entityType != null && !entityType.isBlank()) s = s.and((r, q, cb) -> cb.equal(r.get("entityType"), entityType));
        if (action != null && !action.isBlank()) { String like = "%" + action.trim().toLowerCase() + "%"; s = s.and((r, q, cb) -> cb.like(cb.lower(r.get("action")), like)); }
        if (from != null) s = s.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.<LocalDateTime>get("createdAt"), from.atStartOfDay()));
        if (to != null) s = s.and((r, q, cb) -> cb.lessThan(r.<LocalDateTime>get("createdAt"), to.plusDays(1).atStartOfDay()));
        Page<AuditLog> p = audit.findAll(s, PageRequest.of(Math.max(0, page), 25, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        model.addAttribute("page", p);
        model.addAttribute("users", userService.all());
        model.addAttribute("qs", Web.qs(all, "page"));
        model.addAttribute("actor", actor); model.addAttribute("entityType", entityType); model.addAttribute("action", action);
        model.addAttribute("from", from); model.addAttribute("to", to);
        return "admin/audit";
    }
}
