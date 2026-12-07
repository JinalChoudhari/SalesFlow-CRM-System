package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "tasks")
public class Task {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String activityType;
    @Enumerated(EnumType.STRING)
    @Column(name = "related_entity_type")
    private EntityType relatedEntityType;
    private Long relatedEntityId;
    @ManyToOne @JoinColumn(name = "assigned_to_id")
    private User assignedTo;
    @ManyToOne @JoinColumn(name = "created_by_id")
    private User createdBy;
    private LocalDateTime dueAt;
    @Enumerated(EnumType.STRING)
    private Priority priority = Priority.MEDIUM;
    @Enumerated(EnumType.STRING)
    private TaskStatus status = TaskStatus.PENDING;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(columnDefinition = "TEXT") private String outcome;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public boolean isOverdue() {
        return status != null && status.isOpen() && dueAt != null && dueAt.isBefore(LocalDateTime.now());
    }
}
