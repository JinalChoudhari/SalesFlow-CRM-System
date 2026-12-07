package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {
    List<Task> findByRelatedEntityTypeAndRelatedEntityIdOrderByDueAtDesc(EntityType type, Long id);
    List<Task> findByStatusInAndDueAtBefore(Collection<TaskStatus> statuses, LocalDateTime before);
    List<Task> findByStatusInAndDueAtBetween(Collection<TaskStatus> statuses, LocalDateTime from, LocalDateTime to);
    List<Task> findByAssignedToIdInAndStatusInAndDueAtBetweenOrderByDueAt(Collection<Long> ids, Collection<TaskStatus> statuses, LocalDateTime from, LocalDateTime to);
    List<Task> findByAssignedToIdInAndStatusInAndDueAtBeforeOrderByDueAt(Collection<Long> ids, Collection<TaskStatus> statuses, LocalDateTime before);
    List<Task> findByAssignedToIdInAndDueAtBetweenOrderByDueAt(Collection<Long> ids, LocalDateTime from, LocalDateTime to);
}
