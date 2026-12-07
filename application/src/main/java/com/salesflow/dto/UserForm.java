package com.salesflow.dto;

import com.salesflow.model.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter @Setter
public class UserForm {
    @NotBlank(message = "Full name is required") @Size(max = 100) private String fullName;
    @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") @Size(max = 150) private String email;
    @NotBlank(message = "Username is required") @Pattern(regexp = "^[A-Za-z0-9._-]{3,50}$", message = "3-50 characters: letters, digits, dot, dash, underscore") private String username;
    @Size(max = 30) private String phone;
    @NotBlank(message = "Choose a role") private String roleName;
    private Long managerId;
    private boolean active = true;
    private boolean auditAccess;
    private String password;
}
