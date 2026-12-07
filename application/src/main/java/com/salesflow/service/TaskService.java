package com.salesflow.service;

import com.salesflow.dto.TaskFilter;
import com.salesflow.dto.TaskForm;
import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.util.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {
    private final TaskRepository tasks;
    private final AccessService access;
    private final AuditService audit;
    private final CommunicationService comms;
    private final NotificationService notifications;
    private final DealRepository deals;

    public TaskService(TaskRepository tasks, AccessService access, AuditService audit, CommunicationService comms,
                       NotificationService notifications, DealRepository deals) {
        this.tasks = tasks; this.access = access; this.audit = audit; this.comms = comms;
        this.notifications = notifications; this.deals = deals;
    }

    public record CalendarEvent(Long id, String title, String start, String type, String status, boolean overdue, String url, String assignee) {}

    public Task get(User me, Long id) {
        Task t = tasks.findById(id).orElseThrow(() -> new NotFoundException("Task not found."));
        if (!access.canAccessTask(me, t)) throw new ForbiddenException("You do not have access to this task.");
        return t;
    }

    private Specification<Task> visible(User me) {
        if (me.isAdmin()) return (r, q, cb) -> cb.conjunction();
        List<Long> ids = access.visibleOwnerIds(me);
        return (r, q, cb) -> cb.or(r.get("assignedTo").get("id").in(ids), r.get("createdBy").get("id").in(ids));
    }

    private Specification<Task> spec(User me, TaskFilter f) {
        Specification<Task> s = visible(me);
        if (f.getQ() != null && !f.getQ().isBlank()) {
            String like = "%" + f.getQ().trim().toLowerCase() + "%";
            s = s.and((r, q, cb) -> cb.like(cb.lower(r.get("title")), like));
        }
        if (f.getStatus() != null) s = s.and((r, q, cb) -> cb.equal(r.get("status"), f.getStatus()));
        if (f.getType() != null && !f.getType().isBlank()) s = s.and((r, q, cb) -> cb.equal(r.get("activityType"), f.getType()));
        if (f.getAssignee() != null) s = s.and((r, q, cb) -> cb.equal(r.get("assignedTo").get("id"), f.getAssignee()));
        if (f.isOverdue()) {
            s = s.and((r, q, cb) -> cb.and(r.get("status").in(TaskStatus.PENDING, TaskStatus.IN_PROGRESS),
                    cb.lessThan(r.<LocalDateTime>get("dueAt"), LocalDateTime.now())));
        }
        if (f.getFrom() != null) s = s.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.<LocalDateTime>get("dueAt"), f.getFrom().atStartOfDay()));
        if (f.getTo() != null) s = s.and((r, q, cb) -> cb.lessThan(r.<LocalDateTime>get("dueAt"), f.getTo().plusDays(1).atStartOfDay()));
        return s;
    }

    public Page<Task> search(User me, TaskFilter f, Pageable p) { return tasks.findAll(spec(me, f), p); }
    public List<Task> searchAll(User me, TaskFilter f) { return tasks.findAll(spec(me, f), Sort.by("dueAt")); }
    public List<Task> forEntity(EntityType type, Long id) { return tasks.findByRelatedEntityTypeAndRelatedEntityIdOrderByDueAtDesc(type, id); }

    public TaskForm toForm(Task t) {
        TaskForm f = new TaskForm();
        f.setTitle(t.getTitle()); f.setActivityType(t.getActivityType()); f.setRelatedEntityType(t.getRelatedEntityType());
        f.setRelatedEntityId(t.getRelatedEntityId()); f.setAssignedToId(t.getAssignedTo().getId()); f.setDueAt(t.getDueAt());
        f.setPriority(t.getPriority()); f.setStatus(t.getStatus()); f.setDescription(t.getDescription());
        return f;
    }

    @Transactional
    public Task create(User me, TaskForm f) {
        if (f.getRelatedEntityType() != null) {
            if (f.getRelatedEntityId() == null) throw new BusinessException("Choose the record this activity relates to.");
            access.require(me, f.getRelatedEntityType(), f.getRelatedEntityId());
        }
        User assignee = access.resolveAssignee(me, f.getAssignedToId(), true);
        if (assignee == null) assignee = me;
        Task t = new Task();
        apply(t, f);
        t.setAssignedTo(assignee);
        t.setCreatedBy(me);
        t.setStatus(TaskStatus.PENDING);
        t.setCreatedAt(LocalDateTime.now());
        t = tasks.save(t);
        audit.log(me, "TASK_CREATE", "TASK", t.getId(), "Created activity " + t.getTitle());
        if (t.getRelatedEntityType() != null) {
            comms.system(t.getRelatedEntityType(), t.getRelatedEntityId(), "Activity scheduled: " + t.getTitle(), "Due " + t.getDueAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")), me);
        }
        if (!assignee.getId().equals(me.getId())) {
            notifications.notify(assignee, "Activity assigned", "\"" + t.getTitle() + "\" was assigned to you by " + me.getFullName() + ".", EntityType.TASK, t.getId(), "TASK_ASSIGNED:" + t.getId());
        }
        return t;
    }

    private void apply(Task t, TaskForm f) {
        t.setTitle(Normalizer.text(f.getTitle()));
        t.setActivityType(f.getActivityType());
        t.setRelatedEntityType(f.getRelatedEntityType());
        t.setRelatedEntityId(f.getRelatedEntityType() == null ? null : f.getRelatedEntityId());
        t.setDueAt(f.getDueAt());
        t.setPriority(f.getPriority() == null ? Priority.MEDIUM : f.getPriority());
        t.setDescription(Normalizer.text(f.getDescription()));
        t.setUpdatedAt(LocalDateTime.now());
    }

    @Transactional
    public void update(User me, Long id, TaskForm f) {
        Task t = get(me, id);
        if (!t.getStatus().isOpen()) throw new BusinessException("Completed or cancelled activities cannot be edited.");
        if (f.getRelatedEntityType() != null && f.getRelatedEntityId() != null) access.require(me, f.getRelatedEntityType(), f.getRelatedEntityId());
        boolean dueChanged = !t.getDueAt().equals(f.getDueAt());
        apply(t, f);
        if (f.getAssignedToId() != null && !f.getAssignedToId().equals(t.getAssignedTo().getId())) {
            User to = access.resolveAssignee(me, f.getAssignedToId(), false);
            t.setAssignedTo(to);
            if (!to.getId().equals(me.getId())) {
                notifications.notify(to, "Activity assigned", "\"" + t.getTitle() + "\" was assigned to you by " + me.getFullName() + ".", EntityType.TASK, id, "TASK_ASSIGNED:" + id + ":" + System.currentTimeMillis());
            }
        }
        if (f.getStatus() != null && f.getStatus().isOpen()) t.setStatus(f.getStatus());
        tasks.save(t);
        audit.log(me, "TASK_UPDATE", "TASK", id, "Updated activity " + t.getTitle() + (dueChanged ? " (due date changed)" : ""));
    }

    @Transactional
    public void complete(User me, Long id, String outcome) {
        Task t = get(me, id);
        if (!t.getStatus().isOpen()) throw new BusinessException("This activity is already closed.");
        t.setStatus(TaskStatus.COMPLETED);
        t.setOutcome(Normalizer.text(outcome));
        t.setCompletedAt(LocalDateTime.now());
        t.setUpdatedAt(LocalDateTime.now());
        tasks.save(t);
        audit.log(me, "TASK_COMPLETE", "TASK", id, "Completed activity " + t.getTitle());
        if (t.getRelatedEntityType() != null) {
            comms.add(t.getRelatedEntityType(), t.getRelatedEntityId(), commType(t.getActivityType()), "Completed: " + t.getTitle(), t.getOutcome(), me);
            if (t.getRelatedEntityType() == EntityType.DEAL) {
                deals.findById(t.getRelatedEntityId()).ifPresent(d -> { d.setLastActivityAt(LocalDateTime.now()); d.setInactive(false); deals.save(d); });
            }
        }
    }

    @Transactional
    public void setStatus(User me, Long id, TaskStatus status) {
        Task t = get(me, id);
        if (status == TaskStatus.COMPLETED) throw new BusinessException("Use \"Mark complete\" so the outcome is recorded.");
        if (!t.getStatus().isOpen() && !me.isManagerOrAdmin()) throw new BusinessException("Closed activities cannot be changed.");
        t.setStatus(status);
        t.setUpdatedAt(LocalDateTime.now());
        tasks.save(t);
        audit.log(me, "TASK_STATUS", "TASK", id, "Activity " + t.getTitle() + " set to " + status.getLabel());
    }

    /** Used by automated workflows; no access check. */
    @Transactional
    public Task createSystemTask(String title, String type, EntityType rel, Long relId, User assignee, User createdBy,
                                 LocalDateTime due, Priority priority, String description) {
        Task t = new Task();
        t.setTitle(title); t.setActivityType(type); t.setRelatedEntityType(rel); t.setRelatedEntityId(relId);
        t.setAssignedTo(assignee); t.setCreatedBy(createdBy); t.setDueAt(due);
        t.setPriority(priority == null ? Priority.MEDIUM : priority); t.setStatus(TaskStatus.PENDING);
        t.setDescription(description); t.setCreatedAt(LocalDateTime.now()); t.setUpdatedAt(LocalDateTime.now());
        t = tasks.save(t);
        audit.log(createdBy, "TASK_AUTO", "TASK", t.getId(), "Automatic follow-up created: " + title);
        return t;
    }

    public List<CalendarEvent> calendar(User me, LocalDateTime from, LocalDateTime to) {
        List<Task> list = tasks.findByAssignedToIdInAndDueAtBetweenOrderByDueAt(access.visibleOwnerIds(me), from, to);
        List<CalendarEvent> out = new ArrayList<>();
        for (Task t : list) {
            out.add(new CalendarEvent(t.getId(), t.getTitle(), t.getDueAt().toString(), t.getActivityType(), t.getStatus().name(),
                    t.isOverdue(), "/tasks/" + t.getId(), t.getAssignedTo().getFullName()));
        }
        return out;
    }

    public static CommType commType(String activityType) {
        String a = activityType == null ? "" : activityType.toLowerCase();
        if (a.contains("call")) return CommType.CALL;
        if (a.contains("email")) return CommType.EMAIL;
        if (a.contains("meeting") || a.contains("visit")) return CommType.MEETING;
        if (a.contains("demo")) return CommType.DEMO;
        return CommType.NOTE;
    }
}
