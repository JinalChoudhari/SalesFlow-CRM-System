package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;


public interface SalesTargetRepository extends JpaRepository<SalesTarget, Long> {
    List<SalesTarget> findByPeriodEndGreaterThanEqualAndPeriodStartLessThanEqual(LocalDate from, LocalDate to);
    List<SalesTarget> findAllByOrderByPeriodStartDesc();
}
