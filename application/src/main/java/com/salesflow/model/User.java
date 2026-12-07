package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    private String email;
    private String username;
    private String passwordHash;
    private String phone;
    @ManyToOne @JoinColumn(name = "role_id")
    private Role role;
    @ManyToOne @JoinColumn(name = "manager_id")
    private User manager;
    private boolean active = true;
    private boolean auditAccess;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public boolean isAdmin() { return role != null && Role.ADMIN.equals(role.getRoleName()); }
    public boolean isManager() { return role != null && Role.MANAGER.equals(role.getRoleName()); }
    public boolean isExecutive() { return role != null && Role.EXECUTIVE.equals(role.getRoleName()); }
    public boolean isManagerOrAdmin() { return isAdmin() || isManager(); }
    public String getRoleLabel() {
        if (isAdmin()) return "Admin";
        if (isManager()) return "Sales Manager";
        return "Sales Executive";
    }
}
