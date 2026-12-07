package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "audit_logs")
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne @JoinColumn(name = "actor_id")
    private User actor;
    private String action;
    private String entityType;
    private Long entityId;
    private String summary;
    @Column(columnDefinition = "TEXT") private String details;
    private LocalDateTime createdAt;
}
