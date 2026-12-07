package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne @JoinColumn(name = "user_id")
    private User user;
    private String title;
    private String message;
    @Enumerated(EnumType.STRING)
    private EntityType relatedEntityType;
    private Long relatedEntityId;
    @Column(name = "is_read")
    private boolean read;
    private String dedupKey;
    private LocalDateTime createdAt;

    public String getLink() { return relatedEntityType == null ? "/notifications" : relatedEntityType.url(relatedEntityId); }
}
