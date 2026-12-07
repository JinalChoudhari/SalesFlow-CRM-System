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
public class LeadForm {
    @NotBlank(message = "Lead name is required") @Size(max = 120) private String leadName;
    @Size(max = 150) private String company;
    @Size(max = 150) @Email(message = "Enter a valid email address") private String email;
    @Size(max = 30) @Pattern(regexp = "^[0-9+()\\-.\\s]*$", message = "Phone may only contain digits, spaces and + ( ) - .") private String phone;
    private Long sourceId;
    @Size(max = 100) private String industry;
    @Size(max = 150) private String location;
    @Size(max = 5000) private String requirement;
    @DecimalMin(value = "0", message = "Budget cannot be negative") @Digits(integer = 13, fraction = 2) private BigDecimal budget;
    @NotNull private Priority priority = Priority.MEDIUM;
    private Long ownerId;
    @Size(max = 5000) private String notes;
    private boolean confirmDuplicate;
    @Size(max = 300) private String duplicateReason;
}
