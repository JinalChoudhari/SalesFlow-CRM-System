package com.salesflow.service;

import com.salesflow.model.EntityType;
import com.salesflow.model.Notification;
import com.salesflow.model.User;
import com.salesflow.repository.NotificationRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository repo;
    public NotificationService(NotificationRepository repo) { this.repo = repo; }

    /** Creates an in-app notification; a non-null dedupKey makes it idempotent per user. */
    @Transactional
    public boolean notify(User user, String title, String message, EntityType type, Long entityId, String dedupKey) {
        if (user == null) return false;
        if (dedupKey != null && repo.existsByUserIdAndDedupKey(user.getId(), dedupKey)) return false;
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message != null && message.length() > 500 ? message.substring(0, 500) : message);
        n.setRelatedEntityType(type);
        n.setRelatedEntityId(entityId);
        n.setDedupKey(dedupKey);
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now());
        repo.save(n);
        return true;
    }
}
