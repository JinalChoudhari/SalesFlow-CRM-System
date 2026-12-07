package com.salesflow.security;

import com.salesflow.model.User;
import com.salesflow.repository.UserRepository;
import com.salesflow.service.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Resolves the logged-in user entity for the current request. */
@Component
public class CurrentUser {
    private final UserRepository users;
    public CurrentUser(UserRepository users) { this.users = users; }

    public User getOrNull() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof SalesUserDetails d)) return null;
        return users.findById(d.getId()).orElse(null);
    }

    public User get() {
        User u = getOrNull();
        if (u == null) throw new ForbiddenException("You must be signed in.");
        return u;
    }
}
