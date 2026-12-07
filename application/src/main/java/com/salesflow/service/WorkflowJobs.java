package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.repository.DealRepository;
import com.salesflow.repository.TaskRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Scheduled workflow rules. Every notification is guarded by a deduplication key so it is created once per event/window. */
@Service
@RequiredArgsConstructor
public class WorkflowJobs {
    private static final List<TaskStatus> OPEN = List.of(TaskStatus.PENDING, TaskStatus.IN_PROGRESS);
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("dd MMM, hh:mm a");

    private final TaskRepository tasks;
    private final DealRepository deals;
    private final SettingsService settings;
    private final WorkflowService workflow;
    private final NotificationService notifications;
    private final PipelineService pipeline;
    private final CommunicationService comms;

    /** Approaching follow-ups: the smallest configured interval that has been reached triggers one reminder. */
    @Transactional
    public int taskReminders() {
        List<Integer> intervals = settings.reminderIntervals();
        LocalDateTime now = LocalDateTime.now();
        int created = 0;
        for (Task t : tasks.findByStatusInAndDueAtBetween(OPEN, now, now.plusMinutes(intervals.get(intervals.size() - 1)))) {
            long left = Duration.between(now, t.getDueAt()).toMinutes();
            Integer applicable = null;
            for (int i : intervals) if (left <= i) { applicable = i; break; }
            if (applicable == null) continue;
            String key = "TASK_REMINDER:" + t.getId() + ":" + applicable + ":" + t.getDueAt();
            if (workflow.once("TASK_REMINDER", EntityType.TASK, t.getId(), key, "Reminder window " + applicable + " min")) {
                notifications.notify(t.getAssignedTo(), "Follow-up due soon", "\"" + t.getTitle() + "\" is due " + t.getDueAt().format(F) + ".", EntityType.TASK, t.getId(), key);
                created++;
            }
        }
        return created;
    }

    /** Overdue tasks notify the owner once, and the owner's manager after the configured delay. */
    @Transactional
    public int overdueTasks() {
        LocalDateTime now = LocalDateTime.now();
        int delay = settings.overdueManagerDelayHours();
        int created = 0;
        for (Task t : tasks.findByStatusInAndDueAtBefore(OPEN, now)) {
            String key = "TASK_OVERDUE:" + t.getId() + ":" + t.getDueAt();
            if (workflow.once("TASK_OVERDUE", EntityType.TASK, t.getId(), key, "Task overdue")) {
                notifications.notify(t.getAssignedTo(), "Activity overdue", "\"" + t.getTitle() + "\" was due " + t.getDueAt().format(F) + ".", EntityType.TASK, t.getId(), key);
                created++;
            }
            User manager = t.getAssignedTo().getManager();
            if (manager != null && delay > 0 && t.getDueAt().plusHours(delay).isBefore(now)) {
                String mkey = "TASK_OVERDUE_MGR:" + t.getId() + ":" + t.getDueAt();
                if (workflow.once("TASK_OVERDUE_MANAGER", EntityType.TASK, t.getId(), mkey, "Escalated to manager")) {
                    notifications.notify(manager, "Team activity overdue", t.getAssignedTo().getFullName() + "'s activity \"" + t.getTitle() + "\" is overdue by more than " + delay + " h.",
                            EntityType.TASK, t.getId(), mkey);
                    created++;
                }
            }
        }
        return created;
    }

    /** Open deals with no activity for the configured period are flagged and their owner/manager notified. */
    @Transactional
    public int inactiveDeals() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(settings.inactivityDays());
        int flagged = 0;
        for (Deal d : deals.findByStageInAndInactiveFalseAndLastActivityAtBefore(pipeline.openNames(), cutoff)) {
            d.setInactive(true);
            deals.save(d);
            flagged++;
            String key = "DEAL_INACTIVE:" + d.getId() + ":" + d.getLastActivityAt();
            if (workflow.once("DEAL_INACTIVE", EntityType.DEAL, d.getId(), key, "No activity for " + settings.inactivityDays() + " days")) {
                comms.system(EntityType.DEAL, d.getId(), "Flagged inactive", "No activity for " + settings.inactivityDays() + " days.", null);
                String msg = "Deal \"" + d.getTitle() + "\" has had no activity for " + settings.inactivityDays() + " days.";
                notifications.notify(d.getOwner(), "Inactive deal", msg, EntityType.DEAL, d.getId(), key);
                if (d.getOwner().getManager() != null) notifications.notify(d.getOwner().getManager(), "Inactive deal in your team", d.getOwner().getFullName() + ": " + msg, EntityType.DEAL, d.getId(), key);
            }
        }
        return flagged;
    }
}
