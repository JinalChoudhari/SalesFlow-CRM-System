package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DealRepository extends JpaRepository<Deal, Long>, JpaSpecificationExecutor<Deal> {
    List<Deal> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Deal> findByLeadId(Long leadId);
    List<Deal> findByOwnerIdInAndStageIn(Collection<Long> ownerIds, Collection<String> stages);
    List<Deal> findByOwnerIdInAndInactiveTrueAndStageInOrderByLastActivityAtAsc(Collection<Long> ownerIds, Collection<String> stages);
    List<Deal> findByStageInAndInactiveFalseAndLastActivityAtBefore(Collection<String> stages, LocalDateTime before);
    List<Deal> findByStageIn(Collection<String> stages);
}
