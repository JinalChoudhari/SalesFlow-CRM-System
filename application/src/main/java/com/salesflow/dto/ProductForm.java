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
public class ProductForm {
    @NotBlank(message = "SKU is required") @Size(max = 40) @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "SKU may contain letters, digits, dot, dash and underscore") private String sku;
    @NotBlank(message = "Name is required") @Size(max = 150) private String name;
    @Size(max = 5000) private String description;
    @Size(max = 80) private String category;
    @NotNull(message = "Unit price is required") @DecimalMin(value = "0", message = "Price cannot be negative") @Digits(integer = 13, fraction = 2) private BigDecimal unitPrice;
    @NotNull(message = "Tax rate is required") @DecimalMin("0") @DecimalMax("100") private BigDecimal taxRate = BigDecimal.ZERO;
    @Size(max = 30) private String unitOfMeasure;
    private boolean active = true;
}
