package com.salesflow.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "quotation_items")
public class QuotationItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne @JoinColumn(name = "quotation_id")
    private Quotation quotation;
    @ManyToOne @JoinColumn(name = "product_id")
    private Product product;
    private String skuSnapshot;
    private String nameSnapshot;
    private String descriptionSnapshot;
    private BigDecimal quantity;
    private BigDecimal unitPriceSnapshot;
    private BigDecimal discountPercent = BigDecimal.ZERO;
    private BigDecimal taxRate = BigDecimal.ZERO;
    private BigDecimal lineTotal;
    private int linePosition;
}
