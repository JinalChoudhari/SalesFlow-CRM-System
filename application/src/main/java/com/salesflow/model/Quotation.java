package com.salesflow.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "quotations")
public class Quotation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String quotationNumber;
    private int version = 1;
    @ManyToOne @JoinColumn(name = "customer_id")
    private Customer customer;
    @ManyToOne @JoinColumn(name = "deal_id")
    private Deal deal;
    @ManyToOne @JoinColumn(name = "created_by_id")
    private User createdBy;
    private LocalDate issueDate;
    private LocalDate validUntil;
    @Enumerated(EnumType.STRING)
    private QuotationStatus status = QuotationStatus.DRAFT;
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal discountTotal = BigDecimal.ZERO;
    private BigDecimal taxTotal = BigDecimal.ZERO;
    private BigDecimal grandTotal = BigDecimal.ZERO;
    @Column(columnDefinition = "TEXT") private String terms;
    @Column(columnDefinition = "TEXT") private String notes;
    private String billingDetails;
    private String contactDetails;
    private Long parentId;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @OneToMany(mappedBy = "quotation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("linePosition ASC")
    private List<QuotationItem> items = new ArrayList<>();

    public String getDisplayNumber() { return quotationNumber + (version > 1 ? " v" + version : ""); }
}
