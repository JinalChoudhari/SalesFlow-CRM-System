package com.salesflow.service;

import com.salesflow.model.PipelineStage;
import com.salesflow.repository.PipelineStageRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PipelineService {
    private final PipelineStageRepository repo;
    public PipelineService(PipelineStageRepository repo) { this.repo = repo; }

    public List<PipelineStage> active() { return repo.findByActiveTrueOrderByPosition(); }
    public List<PipelineStage> all() { return repo.findAllByOrderByPosition(); }
    public PipelineStage byName(String name) { return name == null ? null : repo.findByName(name).orElse(null); }
    public List<String> namesOfType(String type) { return repo.findByStageType(type).stream().map(PipelineStage::getName).toList(); }
    public List<String> openNames() { return namesOfType(PipelineStage.OPEN); }
    public List<String> wonNames() { return namesOfType(PipelineStage.WON); }
    public List<String> lostNames() { return namesOfType(PipelineStage.LOST); }
    public List<String> closedNames() {
        return repo.findAllByOrderByPosition().stream().filter(s -> !s.isOpenStage()).map(PipelineStage::getName).toList();
    }
    public boolean isOpen(String stageName) { PipelineStage s = byName(stageName); return s != null && s.isOpenStage(); }
    public PipelineStage firstOpen() {
        return active().stream().filter(PipelineStage::isOpenStage).findFirst().orElseThrow(() -> new BusinessException("No open pipeline stage is configured."));
    }
}
