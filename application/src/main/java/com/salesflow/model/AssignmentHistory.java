package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "assignment_history")
public class AssignmentHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    private EntityType entityType;
    private Long entityId;
    @ManyToOne @JoinColumn(name = "from_user_id")
    private User fromUser;
    @ManyToOne @JoinColumn(name = "to_user_id")
    private User toUser;
    @ManyToOne @JoinColumn(name = "assigned_by_id")
    private User assignedBy;
    private LocalDateTime assignedAt;
}
