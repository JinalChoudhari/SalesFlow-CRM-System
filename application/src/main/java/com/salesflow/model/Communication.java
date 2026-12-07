package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "communications")
public class Communication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private EntityType relatedEntityType;
    private Long relatedEntityId;
    @Enumerated(EnumType.STRING)
    private CommType communicationType;
    private String subject;
    @Column(columnDefinition = "TEXT") private String notes;
    @ManyToOne @JoinColumn(name = "created_by_id")
    private User createdBy;
    private LocalDateTime createdAt;
}
