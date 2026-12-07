package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface QuotationRepository extends JpaRepository<Quotation, Long>, JpaSpecificationExecutor<Quotation> {
    List<Quotation> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Quotation> findByDealIdOrderByCreatedAtDesc(Long dealId);
    List<Quotation> findByStatusAndValidUntilBefore(QuotationStatus status, LocalDate date);
    List<Quotation> findByCreatedByIdInOrderByCreatedAtDesc(Collection<Long> ids);
    int countByQuotationNumber(String number);
    Optional<Quotation> findTopByQuotationNumberOrderByVersionDesc(String number);
}
