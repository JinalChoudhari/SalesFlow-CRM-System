package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.repository.CommunicationRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Communication history + activity timeline (system events are stored as SYSTEM entries). */
@Service
public class CommunicationService {
    private final CommunicationRepository repo;
    public CommunicationService(CommunicationRepository repo) { this.repo = repo; }

    @Transactional
    public Communication add(EntityType type, Long id, CommType ct, String subject, String notes, User by) {
        Communication c = new Communication();
        c.setRelatedEntityType(type);
        c.setRelatedEntityId(id);
        c.setCommunicationType(ct);
        c.setSubject(subject != null && subject.length() > 200 ? subject.substring(0, 200) : subject);
        c.setNotes(notes);
        c.setCreatedBy(by);
        c.setCreatedAt(LocalDateTime.now());
        return repo.save(c);
    }

    public void system(EntityType type, Long id, String subject, String notes, User by) {
        add(type, id, CommType.SYSTEM, subject, notes, by);
    }

    public List<Communication> timeline(EntityType type, Long id) {
        return repo.findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(type, id);
    }
}
