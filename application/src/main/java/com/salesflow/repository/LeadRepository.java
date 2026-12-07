package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface LeadRepository extends JpaRepository<Lead, Long>, JpaSpecificationExecutor<Lead> {
    List<Lead> findByEmailNormalized(String email);
    List<Lead> findByPhoneNormalized(String phone);
    List<Lead> findByCompanyIgnoreCaseAndLeadNameIgnoreCase(String company, String name);
    List<Lead> findByConvertedCustomerId(Long customerId);
    List<Lead> findTop10ByOwnerIsNullOrderByCreatedAtDesc();
    long countByOwnerIsNull();
}
