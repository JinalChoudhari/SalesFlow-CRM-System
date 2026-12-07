package com.salesflow.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity @Table(name = "attachments")
public class Attachment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String originalName;
    private String storageName;
    private String storagePath;
    private String contentType;
    private long fileSize;
    @ManyToOne @JoinColumn(name = "uploaded_by_id")
    private User uploadedBy;
    @Enumerated(EnumType.STRING)
    private EntityType relatedEntityType;
    private Long relatedEntityId;
    private LocalDateTime createdAt;

    public String getSizeLabel() {
        if (fileSize < 1024) return fileSize + " B";
        if (fileSize < 1024 * 1024) return String.format("%.1f KB", fileSize / 1024.0);
        return String.format("%.1f MB", fileSize / (1024.0 * 1024.0));
    }
    public boolean isInlineViewable() {
        String n = originalName == null ? "" : originalName.toLowerCase();
        return n.endsWith(".pdf") || n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
    }
}
