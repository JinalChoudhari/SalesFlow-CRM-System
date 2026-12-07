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
public class CustomerForm {
    @NotBlank(message = "Contact name is required") @Size(max = 120) private String customerName;
    @Size(max = 150) private String company;
    @Size(max = 150) @Email(message = "Enter a valid email address") private String email;
    @Size(max = 30) @Pattern(regexp = "^[0-9+()\\-.\\s]*$", message = "Phone may only contain digits, spaces and + ( ) - .") private String phone;
    @Size(max = 100) private String industry;
    @Size(max = 300) private String address;
    private CustomerStatus status = CustomerStatus.NEW;
    private Long ownerId;
    @Size(max = 5000) private String notes;
    @Size(max = 5000) private String preferences;
    @Size(max = 5000) private String requirements;
    private boolean confirmDuplicate;
    @Size(max = 300) private String duplicateReason;
}
