package com.salesflow.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "leads")
public class Lead {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String leadName;
    private String company;
    private String email;
    private String emailNormalized;
    private String phone;
    private String phoneNormalized;
    @ManyToOne @JoinColumn(name = "source_id")
    private LeadSource source;
    private String industry;
    private String location;
    @Column(columnDefinition = "TEXT") private String requirement;
    private BigDecimal budget;
    @Enumerated(EnumType.STRING)
    private Priority priority = Priority.MEDIUM;
    @Enumerated(EnumType.STRING)
    private LeadStatus status = LeadStatus.NEW;
    @ManyToOne @JoinColumn(name = "owner_id")
    private User owner;
    @ManyToOne @JoinColumn(name = "assigned_by_id")
    private User assignedBy;
    @ManyToOne @JoinColumn(name = "created_by_id")
    private User createdBy;
    @Column(columnDefinition = "TEXT") private String notes;
    @ManyToOne @JoinColumn(name = "converted_customer_id")
    private Customer convertedCustomer;
    private LocalDateTime convertedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
