package com.salesflow.repository;

import com.salesflow.model.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;


public interface PipelineStageRepository extends JpaRepository<PipelineStage, Long> {
    List<PipelineStage> findAllByOrderByPosition();
    List<PipelineStage> findByActiveTrueOrderByPosition();
    Optional<PipelineStage> findByName(String name);
    List<PipelineStage> findByStageType(String stageType);
}
