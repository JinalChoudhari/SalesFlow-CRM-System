package com.salesflow.service;

import com.salesflow.model.EntityType;
import com.salesflow.model.WorkflowEvent;
import com.salesflow.repository.WorkflowEventRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Idempotent workflow event log: the deduplication key guarantees an event/window is processed once. */
@Service
public class WorkflowService {
    private final WorkflowEventRepository repo;
    public WorkflowService(WorkflowEventRepository repo) { this.repo = repo; }

    /** @return true if this key was not seen before (caller should now perform the action). */
    @Transactional
    public boolean once(String eventType, EntityType type, Long entityId, String dedupKey, String details) {
        if (repo.existsByDeduplicationKey(dedupKey)) return false;
        WorkflowEvent e = new WorkflowEvent();
        e.setEventType(eventType);
        e.setRelatedEntityType(type);
        e.setRelatedEntityId(entityId);
        e.setEventTime(LocalDateTime.now());
        e.setProcessingStatus("PROCESSED");
        e.setDeduplicationKey(dedupKey.length() > 190 ? dedupKey.substring(0, 190) : dedupKey);
        e.setDetails(details != null && details.length() > 500 ? details.substring(0, 500) : details);
        repo.save(e);
        return true;
    }
}
