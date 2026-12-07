package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "customers")
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String customerName;
    private String company;
    private String email;
    private String emailNormalized;
    private String phone;
    private String phoneNormalized;
    private String industry;
    private String address;
    @Enumerated(EnumType.STRING)
    private CustomerStatus status = CustomerStatus.NEW;
    @ManyToOne @JoinColumn(name = "owner_id")
    private User owner;
    @ManyToOne @JoinColumn(name = "created_by_id")
    private User createdBy;
    @Column(columnDefinition = "TEXT") private String notes;
    @Column(columnDefinition = "TEXT") private String preferences;
    @Column(columnDefinition = "TEXT") private String requirements;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
