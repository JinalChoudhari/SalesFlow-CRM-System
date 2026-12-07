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
public class ProfileForm {
    @NotBlank(message = "Full name is required") @Size(max = 100) private String fullName;
    @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") @Size(max = 150) private String email;
    @Size(max = 30) private String phone;
}
