package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "duplicate_reviews")
public class DuplicateReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String entityType;
    private Long candidateRecordId;
    private String matchedType;
    private Long matchedRecordId;
    private String matchReason;
    private String reviewStatus;
    private String reasonNote;
    @ManyToOne @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;
    private LocalDateTime createdAt;
}
