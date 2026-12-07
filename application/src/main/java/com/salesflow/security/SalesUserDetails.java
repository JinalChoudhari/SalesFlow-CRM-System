package com.salesflow.security;

import com.salesflow.model.User;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class SalesUserDetails implements UserDetails {
    private final Long id;
    private final String username;
    private final String passwordHash;
    private final boolean active;
    private final String fullName;
    private final List<GrantedAuthority> authorities;

    public SalesUserDetails(User u) {
        this.id = u.getId();
        this.username = u.getUsername();
        this.passwordHash = u.getPasswordHash();
        this.active = u.isActive();
        this.fullName = u.getFullName();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().getRoleName()));
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return active; }
}
