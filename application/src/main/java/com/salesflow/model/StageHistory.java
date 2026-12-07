package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "stage_history")
public class StageHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne @JoinColumn(name = "deal_id")
    private Deal deal;
    private String fromStage;
    private String toStage;
    @ManyToOne @JoinColumn(name = "changed_by_id")
    private User changedBy;
    private LocalDateTime changedAt;
}
