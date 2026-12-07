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
public class QuotationForm {
    @NotNull(message = "Choose a customer") private Long customerId;
    private Long dealId;
    @NotNull(message = "Validity date is required") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate validUntil;
    @Size(max = 5000) private String terms;
    @Size(max = 5000) private String notes;
    @Size(max = 500) private String billingDetails;
    @Size(max = 300) private String contactDetails;
    private List<LineForm> lines = new ArrayList<>();

    @Getter @Setter
    public static class LineForm {
        private Long productId;
        private BigDecimal quantity;
        private BigDecimal unitPrice;
        private BigDecimal discountPercent;
    }
}
