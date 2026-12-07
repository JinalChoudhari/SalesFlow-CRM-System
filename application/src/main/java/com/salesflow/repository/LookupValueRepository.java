package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;


public interface LookupValueRepository extends JpaRepository<LookupValue, Long> {
    List<LookupValue> findByCategoryAndActiveTrueOrderByLabel(String category);
    List<LookupValue> findByCategoryOrderByLabel(String category);
    boolean existsByCategoryAndLabelIgnoreCase(String category, String label);
}
