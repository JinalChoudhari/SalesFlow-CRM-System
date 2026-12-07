package com.salesflow.service;

import com.salesflow.model.AppSetting;
import com.salesflow.model.LeadStatus;
import com.salesflow.repository.AppSettingRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Key/value application settings, cached in memory and persisted in app_settings. */
@Service
public class SettingsService {
    public static final String LEAD_TRANSITIONS = "lead.transitions";
    private final AppSettingRepository repo;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private volatile boolean loaded = false;

    public SettingsService(AppSettingRepository repo) { this.repo = repo; }

    private void ensureLoaded() {
        if (loaded) return;
        synchronized (this) {
            if (loaded) return;
            cache.clear();
            for (AppSetting s : repo.findAll()) if (s.getSettingValue() != null) cache.put(s.getSettingKey(), s.getSettingValue());
            loaded = true;
        }
    }

    public String get(String key, String def) { ensureLoaded(); return cache.getOrDefault(key, def); }

    public int getInt(String key, int def) {
        try { return Integer.parseInt(get(key, String.valueOf(def)).trim()); } catch (NumberFormatException e) { return def; }
    }

    public BigDecimal getDecimal(String key, BigDecimal def) {
        try { return new BigDecimal(get(key, def.toPlainString()).trim()); } catch (NumberFormatException e) { return def; }
    }

    @Transactional
    public void set(String key, String value) {
        AppSetting s = repo.findById(key).orElseGet(() -> { AppSetting n = new AppSetting(); n.setSettingKey(key); return n; });
        s.setSettingValue(value);
        s.setUpdatedAt(LocalDateTime.now());
        repo.save(s);
        ensureLoaded();
        if (value == null) cache.remove(key); else cache.put(key, value);
    }

    public String currencySymbol() { return get("currency.symbol", "₹"); }
    public int inactivityDays() { return Math.max(1, getInt("deal.inactivity_days", 14)); }
    public int overdueManagerDelayHours() { return Math.max(0, getInt("reminder.overdue_manager_delay_hours", 24)); }
    public long maxUploadBytes() { return Math.max(1, getInt("attachment.max_mb", 10)) * 1024L * 1024L; }

    public List<Integer> reminderIntervals() {
        List<Integer> out = new ArrayList<>();
        for (String p : get("reminder.intervals", "1440,60").split(",")) {
            try { int v = Integer.parseInt(p.trim()); if (v > 0) out.add(v); } catch (NumberFormatException ignored) { }
        }
        if (out.isEmpty()) out.add(60);
        Collections.sort(out);
        return out;
    }

    public Set<String> allowedExtensions() {
        Set<String> set = new LinkedHashSet<>();
        for (String e : get("attachment.extensions", "pdf,png,jpg,jpeg").split(",")) {
            String t = e.trim().toLowerCase(Locale.ROOT).replace(".", "");
            if (!t.isEmpty()) set.add(t);
        }
        return set;
    }

    /** Configurable lead status transitions, stored as "NEW:CONTACTED,LOST;CONTACTED:QUALIFIED". */
    public Map<LeadStatus, List<LeadStatus>> leadTransitions() {
        Map<LeadStatus, List<LeadStatus>> map = new EnumMap<>(LeadStatus.class);
        for (String rule : get(LEAD_TRANSITIONS, "").split("[;\\n]")) {
            String[] kv = rule.split(":", 2);
            if (kv.length < 2) continue;
            try {
                LeadStatus from = LeadStatus.valueOf(kv[0].trim());
                List<LeadStatus> to = new ArrayList<>();
                for (String t : kv[1].split(",")) if (!t.isBlank()) to.add(LeadStatus.valueOf(t.trim()));
                map.put(from, to);
            } catch (IllegalArgumentException ignored) { }
        }
        return map;
    }
}
