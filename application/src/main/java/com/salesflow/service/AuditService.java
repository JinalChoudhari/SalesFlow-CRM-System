package com.salesflow.service;

import com.salesflow.model.AuditLog;
import com.salesflow.model.User;
import com.salesflow.repository.AuditLogRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditLogRepository repo;
    public AuditService(AuditLogRepository repo) { this.repo = repo; }

    @Transactional
    public void log(User actor, String action, String entityType, Long entityId, String summary, String details) {
        AuditLog a = new AuditLog();
        a.setActor(actor);
        a.setAction(action);
        a.setEntityType(entityType);
        a.setEntityId(entityId);
        a.setSummary(summary != null && summary.length() > 500 ? summary.substring(0, 500) : summary);
        a.setDetails(details);
        a.setCreatedAt(LocalDateTime.now());
        repo.save(a);
    }

    public void log(User actor, String action, String entityType, Long entityId, String summary) {
        log(actor, action, entityType, entityId, summary, null);
    }
}
