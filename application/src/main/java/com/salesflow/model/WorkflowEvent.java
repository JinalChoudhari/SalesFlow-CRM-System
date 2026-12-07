package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "workflow_events")
public class WorkflowEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String eventType;
    @Enumerated(EnumType.STRING)
    private EntityType relatedEntityType;
    private Long relatedEntityId;
    private LocalDateTime eventTime;
    private String processingStatus;
    private String deduplicationKey;
    private String details;
}
