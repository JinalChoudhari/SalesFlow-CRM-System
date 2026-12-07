package com.salesflow.service;

import com.salesflow.dto.PasswordForm;
import com.salesflow.dto.ProfileForm;
import com.salesflow.dto.UserForm;
import com.salesflow.model.Role;
import com.salesflow.model.User;
import com.salesflow.repository.RoleRepository;
import com.salesflow.repository.UserRepository;
import com.salesflow.util.Normalizer;
import com.salesflow.util.PasswordPolicy;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public List<User> all() { return users.findAllByOrderByFullName(); }
    public List<User> managers() { return users.findByRole_RoleNameAndActiveTrueOrderByFullName(Role.MANAGER); }
    public User get(Long id) { return users.findById(id).orElseThrow(() -> new NotFoundException("User not found.")); }

    public UserForm toForm(User u) {
        UserForm f = new UserForm();
        f.setFullName(u.getFullName()); f.setEmail(u.getEmail()); f.setUsername(u.getUsername()); f.setPhone(u.getPhone());
        f.setRoleName(u.getRole().getRoleName()); f.setManagerId(u.getManager() == null ? null : u.getManager().getId());
        f.setActive(u.isActive()); f.setAuditAccess(u.isAuditAccess());
        return f;
    }

    @Transactional
    public User save(User admin, Long id, UserForm f) {
        String email = Normalizer.email(f.getEmail());
        String username = f.getUsername().trim();
        User u;
        if (id == null) {
            u = new User();
            u.setCreatedAt(LocalDateTime.now());
            if (users.existsByEmailIgnoreCase(email)) throw new BusinessException("That email address is already in use.");
            if (users.existsByUsernameIgnoreCase(username)) throw new BusinessException("That username is already taken.");
            String err = PasswordPolicy.validate(f.getPassword());
            if (err != null) throw new BusinessException(err);
        } else {
            u = get(id);
            users.findByEmailIgnoreCase(email).ifPresent(o -> { if (!o.getId().equals(id)) throw new BusinessException("That email address is already in use."); });
            users.findByUsernameIgnoreCase(username).ifPresent(o -> { if (!o.getId().equals(id)) throw new BusinessException("That username is already taken."); });
            if (f.getPassword() != null && !f.getPassword().isBlank()) {
                String err = PasswordPolicy.validate(f.getPassword());
                if (err != null) throw new BusinessException(err);
            }
        }
        Role role = roles.findByRoleName(f.getRoleName()).orElseThrow(() -> new BusinessException("Choose a valid role."));
        if (id != null && admin.getId().equals(id)) {
            if (!Role.ADMIN.equals(role.getRoleName())) throw new BusinessException("You cannot remove your own admin role.");
            if (!f.isActive()) throw new BusinessException("You cannot deactivate your own account.");
        }
        User manager = null;
        if (Role.EXECUTIVE.equals(role.getRoleName()) && f.getManagerId() != null) {
            manager = get(f.getManagerId());
            if (!manager.isManager()) throw new BusinessException("The selected team lead is not a sales manager.");
        }
        u.setFullName(f.getFullName().trim());
        u.setEmail(email);
        u.setUsername(username);
        u.setPhone(Normalizer.text(f.getPhone()));
        boolean roleChanged = id != null && !u.getRole().getRoleName().equals(role.getRoleName());
        u.setRole(role);
        u.setManager(manager);
        u.setActive(f.isActive());
        u.setAuditAccess(Role.ADMIN.equals(role.getRoleName()) || (Role.MANAGER.equals(role.getRoleName()) && f.isAuditAccess()));
        if (f.getPassword() != null && !f.getPassword().isBlank()) u.setPasswordHash(encoder.encode(f.getPassword()));
        u.setUpdatedAt(LocalDateTime.now());
        u = users.save(u);
        audit.log(admin, id == null ? "USER_CREATE" : "USER_UPDATE", "USER", u.getId(), (id == null ? "Created user " : "Updated user ") + u.getUsername(),
                "Role: " + role.getRoleName() + ", active: " + u.isActive() + (roleChanged ? " (role changed)" : "")
                        + (f.getPassword() != null && !f.getPassword().isBlank() ? ", password reset" : ""));
        return u;
    }

    @Transactional
    public void toggleActive(User admin, Long id) {
        if (admin.getId().equals(id)) throw new BusinessException("You cannot deactivate your own account.");
        User u = get(id);
        u.setActive(!u.isActive());
        u.setUpdatedAt(LocalDateTime.now());
        users.save(u);
        audit.log(admin, "USER_TOGGLE", "USER", id, (u.isActive() ? "Activated " : "Deactivated ") + u.getUsername());
    }

    @Transactional
    public void updateProfile(User me, ProfileForm f) {
        String email = Normalizer.email(f.getEmail());
        users.findByEmailIgnoreCase(email).ifPresent(o -> { if (!o.getId().equals(me.getId())) throw new BusinessException("That email address is already in use."); });
        User u = get(me.getId());
        u.setFullName(f.getFullName().trim());
        u.setEmail(email);
        u.setPhone(Normalizer.text(f.getPhone()));
        u.setUpdatedAt(LocalDateTime.now());
        users.save(u);
        audit.log(me, "PROFILE_UPDATE", "USER", u.getId(), "Updated own profile");
    }

    @Transactional
    public void changePassword(User me, PasswordForm f) {
        User u = get(me.getId());
        if (f.getCurrentPassword() == null || !encoder.matches(f.getCurrentPassword(), u.getPasswordHash())) throw new BusinessException("The current password is incorrect.");
        if (f.getNewPassword() == null || !f.getNewPassword().equals(f.getConfirmPassword())) throw new BusinessException("The new passwords do not match.");
        String err = PasswordPolicy.validate(f.getNewPassword());
        if (err != null) throw new BusinessException(err);
        u.setPasswordHash(encoder.encode(f.getNewPassword()));
        u.setUpdatedAt(LocalDateTime.now());
        users.save(u);
        audit.log(me, "PASSWORD_CHANGE", "USER", u.getId(), "Changed own password");
    }
}
