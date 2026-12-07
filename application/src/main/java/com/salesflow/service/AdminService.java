package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.repository.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lookup values, pipeline stages and configuration settings. */
@Service
@RequiredArgsConstructor
public class AdminService {
    private final LookupValueRepository lookups;
    private final LeadSourceRepository sources;
    private final PipelineStageRepository stages;
    private final SettingsService settings;
    private final AuditService audit;

    public List<LookupValue> lookups(String category) { return lookups.findByCategoryOrderByLabel(category); }
    public List<LookupValue> activeLookups(String category) { return lookups.findByCategoryAndActiveTrueOrderByLabel(category); }
    public List<LeadSource> allSources() { return sources.findAllByOrderBySourceName(); }
    public List<LeadSource> activeSources() { return sources.findByActiveTrueOrderBySourceName(); }

    @Transactional
    public void addLookup(User me, String category, String label) {
        if (!Set.of(LookupValue.INDUSTRY, LookupValue.TASK_TYPE, LookupValue.LOSS_REASON).contains(category)) throw new BusinessException("Unknown list.");
        if (label == null || label.isBlank() || label.length() > 100) throw new BusinessException("Enter a value (up to 100 characters).");
        if (lookups.existsByCategoryAndLabelIgnoreCase(category, label.trim())) throw new BusinessException("That value already exists.");
        LookupValue v = new LookupValue();
        v.setCategory(category); v.setLabel(label.trim());
        lookups.save(v);
        audit.log(me, "LOOKUP_ADD", "SETTING", v.getId(), "Added " + category + " value " + v.getLabel());
    }

    @Transactional
    public void toggleLookup(User me, Long id) {
        LookupValue v = lookups.findById(id).orElseThrow(() -> new NotFoundException("Value not found."));
        v.setActive(!v.isActive());
        lookups.save(v);
        audit.log(me, "LOOKUP_TOGGLE", "SETTING", id, (v.isActive() ? "Activated " : "Deactivated ") + v.getCategory() + " value " + v.getLabel());
    }

    @Transactional
    public void addSource(User me, String name) {
        if (name == null || name.isBlank() || name.length() > 60) throw new BusinessException("Enter a source name (up to 60 characters).");
        if (sources.findBySourceNameIgnoreCase(name.trim()).isPresent()) throw new BusinessException("That source already exists.");
        LeadSource s = new LeadSource();
        s.setSourceName(name.trim());
        sources.save(s);
        audit.log(me, "LOOKUP_ADD", "SETTING", s.getId(), "Added lead source " + s.getSourceName());
    }

    @Transactional
    public void toggleSource(User me, Long id) {
        LeadSource s = sources.findById(id).orElseThrow(() -> new NotFoundException("Source not found."));
        s.setActive(!s.isActive());
        sources.save(s);
        audit.log(me, "LOOKUP_TOGGLE", "SETTING", id, (s.isActive() ? "Activated " : "Deactivated ") + "lead source " + s.getSourceName());
    }

    @Transactional
    public void updateStage(User me, Long id, int probability, int position, boolean active) {
        PipelineStage s = stages.findById(id).orElseThrow(() -> new NotFoundException("Stage not found."));
        if (probability < 0 || probability > 100) throw new BusinessException("Probability must be between 0 and 100.");
        if (position < 1 || position > 99) throw new BusinessException("Position must be between 1 and 99.");
        if (!s.isOpenStage() && !active) throw new BusinessException("The Won and Lost stages must stay active.");
        String before = s.getDefaultProbability() + "% pos " + s.getPosition() + " active " + s.isActive();
        s.setDefaultProbability(s.isWon() ? 100 : s.isLost() ? 0 : probability);
        s.setPosition(position);
        s.setActive(active);
        stages.save(s);
        audit.log(me, "STAGE_UPDATE", "SETTING", id, "Updated pipeline stage " + s.getName(), "Before: " + before + " After: " + s.getDefaultProbability() + "% pos " + position + " active " + active);
    }

    @Transactional
    public void addStage(User me, String name, int probability, int position) {
        if (name == null || name.isBlank() || name.length() > 50) throw new BusinessException("Enter a stage name (up to 50 characters).");
        if (stages.findByName(name.trim()).isPresent()) throw new BusinessException("A stage with that name already exists.");
        if (probability < 0 || probability > 100) throw new BusinessException("Probability must be between 0 and 100.");
        PipelineStage s = new PipelineStage();
        s.setName(name.trim()); s.setDefaultProbability(probability); s.setPosition(Math.max(1, Math.min(99, position))); s.setStageType(PipelineStage.OPEN);
        stages.save(s);
        audit.log(me, "STAGE_ADD", "SETTING", s.getId(), "Added pipeline stage " + s.getName());
    }

    /** Keys editable by administrators on the system settings page. */
    public static final List<String> ADMIN_KEYS = List.of("company.name", "company.address", "company.email", "company.phone", "currency.symbol",
            "quotation.validity_days", "quotation.default_terms", "attachment.max_mb", "attachment.extensions",
            "customer.high_value_threshold", "customer.regular_min_wins", "customer.new_days", "customer.inactive_days");
    /** Keys editable by managers and admins (workflow thresholds). */
    public static final List<String> WORKFLOW_KEYS = List.of("reminder.intervals", "reminder.overdue_manager_delay_hours", "deal.inactivity_days");

    private static final Set<String> INT_KEYS = Set.of("quotation.validity_days", "attachment.max_mb", "customer.regular_min_wins", "customer.new_days",
            "customer.inactive_days", "reminder.overdue_manager_delay_hours", "deal.inactivity_days", "customer.high_value_threshold");

    @Transactional
    public void saveSettings(User me, Map<String, String> values, List<String> allowedKeys) {
        for (String key : allowedKeys) {
            if (!values.containsKey(key)) continue;
            String v = values.get(key) == null ? "" : values.get(key).trim();
            if (INT_KEYS.contains(key)) {
                try { if (Long.parseLong(v) < 0) throw new NumberFormatException(); }
                catch (NumberFormatException e) { throw new BusinessException("\"" + key + "\" must be a whole number of zero or more."); }
            }
            if (key.equals("reminder.intervals")) {
                for (String p : v.split(",")) {
                    try { if (Integer.parseInt(p.trim()) <= 0) throw new NumberFormatException(); }
                    catch (NumberFormatException e) { throw new BusinessException("Reminder intervals must be positive minutes separated by commas, e.g. 1440,60."); }
                }
            }
            if (key.equals("attachment.extensions") && v.isBlank()) throw new BusinessException("Allow at least one file type.");
            if ((key.equals("deal.inactivity_days") || key.equals("attachment.max_mb") || key.equals("quotation.validity_days")) && Long.parseLong(v) < 1) throw new BusinessException("\"" + key + "\" must be at least 1.");
            if (key.length() > 80 || v.length() > 2000) throw new BusinessException("A value is too long.");
            settings.set(key, v);
        }
        audit.log(me, "SETTINGS_UPDATE", "SETTING", null, "Updated settings: " + String.join(", ", allowedKeys.stream().filter(values::containsKey).toList()));
    }

    @Transactional
    public void saveLeadTransitions(User me, String text) {
        String normalized = String.join(";", Arrays.stream(text == null ? new String[0] : text.split("[;\\n\\r]+")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        for (String rule : normalized.split(";")) {
            if (rule.isEmpty()) continue;
            String[] kv = rule.split(":", 2);
            try {
                LeadStatus.valueOf(kv[0].trim());
                if (kv.length > 1) for (String t : kv[1].split(",")) if (!t.isBlank()) LeadStatus.valueOf(t.trim());
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Invalid rule \"" + rule + "\". Use status names such as NEW:CONTACTED,LOST.");
            }
        }
        settings.set(SettingsService.LEAD_TRANSITIONS, normalized);
        audit.log(me, "SETTINGS_UPDATE", "SETTING", null, "Updated lead status transition rules");
    }
}
