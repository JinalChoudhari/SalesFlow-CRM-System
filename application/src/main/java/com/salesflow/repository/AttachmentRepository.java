package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;


public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(EntityType type, Long id);
    List<Attachment> findTop500ByOrderByCreatedAtDesc();
    Page<Attachment> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
