package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;


public interface LeadSourceRepository extends JpaRepository<LeadSource, Long> {
    List<LeadSource> findByActiveTrueOrderBySourceName();
    List<LeadSource> findAllByOrderBySourceName();
    Optional<LeadSource> findBySourceNameIgnoreCase(String name);
}
