package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;


public interface CommunicationRepository extends JpaRepository<Communication, Long> {
    List<Communication> findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(EntityType type, Long id);
    Optional<Communication> findTopByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(EntityType type, Long id);
    List<Communication> findTop10ByCreatedByIdInOrderByCreatedAtDesc(Collection<Long> userIds);
    List<Communication> findTop10ByCreatedByIdInAndCommunicationTypeNotOrderByCreatedAtDesc(Collection<Long> userIds, CommType type);
}
