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
public class TargetForm {
    @NotBlank(message = "Choose who the target is for") private String scope;   // "U:<userId>" or "T:<managerId>"
    @NotBlank private String periodType = "MONTHLY";
    @NotNull(message = "Choose a date inside the period") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate anchorDate = LocalDate.now();
    @NotNull(message = "Target amount is required") @DecimalMin(value = "1", message = "Target must be greater than zero") @Digits(integer = 13, fraction = 2) private BigDecimal targetAmount;
}
