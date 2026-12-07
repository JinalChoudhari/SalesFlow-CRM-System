package com.salesflow.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "deals")
public class Deal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    @ManyToOne @JoinColumn(name = "customer_id")
    private Customer customer;
    @ManyToOne @JoinColumn(name = "lead_id")
    private Lead lead;
    @ManyToOne @JoinColumn(name = "owner_id")
    private User owner;
    private BigDecimal amount = BigDecimal.ZERO;
    private int probability;
    private String stage;
    private LocalDate expectedCloseDate;
    private String source;
    @Column(columnDefinition = "TEXT") private String notes;
    private String outcomeReason;
    private BigDecimal finalValue;
    private LocalDateTime closedAt;
    private LocalDateTime lastActivityAt;
    private boolean inactive;
    @ManyToOne @JoinColumn(name = "created_by_id")
    private User createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public BigDecimal getWeightedValue() {
        if (amount == null) return BigDecimal.ZERO;
        return amount.multiply(BigDecimal.valueOf(probability)).divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
    }
}
