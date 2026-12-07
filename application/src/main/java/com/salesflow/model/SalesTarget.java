package com.salesflow.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "sales_targets")
public class SalesTarget {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne @JoinColumn(name = "user_id")
    private User user;
    @ManyToOne @JoinColumn(name = "team_manager_id")
    private User teamManager;
    private String periodType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal targetAmount;
    @ManyToOne @JoinColumn(name = "created_by_id")
    private User createdBy;
    private LocalDateTime createdAt;

    public String getOwnerLabel() {
        if (user != null) return user.getFullName();
        return teamManager == null ? "-" : "Team " + teamManager.getFullName();
    }
}
