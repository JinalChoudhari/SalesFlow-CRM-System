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
public class DealForm {
    @NotBlank(message = "Deal title is required") @Size(max = 150) private String title;
    @NotNull(message = "Choose a customer") private Long customerId;
    private Long leadId;
    private Long ownerId;
    @NotNull(message = "Amount is required") @DecimalMin(value = "0", message = "Amount cannot be negative") @Digits(integer = 13, fraction = 2) private BigDecimal amount;
    @Min(0) @Max(100) private Integer probability;
    private String stage;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate expectedCloseDate;
    @Size(max = 60) private String source;
    @Size(max = 5000) private String notes;
}
