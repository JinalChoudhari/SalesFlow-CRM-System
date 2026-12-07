package com.salesflow.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Runs the native aggregate queries in {@link Sql}. */
@Repository
public class StatsRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public StatsRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Scope(List<Long> ids, boolean includeUnassigned) {}

    public static final LocalDate EPOCH = LocalDate.of(2000, 1, 1);
    public static final LocalDate FAR = LocalDate.of(2100, 1, 1);

    /** @param from inclusive first day, @param to inclusive last day */
    public List<Map<String, Object>> rows(String sql, Scope scope, LocalDate from, LocalDate to) {
        Map<String, Object> p = new HashMap<>();
        p.put("ids", scope.ids().isEmpty() ? List.of(-1L) : scope.ids());
        p.put("inclNull", scope.includeUnassigned() ? 1 : 0);
        p.put("from", from.atStartOfDay());
        p.put("to", to.plusDays(1).atStartOfDay());
        p.put("fromD", from);
        p.put("toD", to);
        p.put("now", LocalDateTime.now());
        return jdbc.queryForList(sql, p);
    }

    public List<Map<String, Object>> rows(String sql, Scope scope) { return rows(sql, scope, EPOCH, FAR); }

    public Map<String, Object> one(String sql, Scope scope, LocalDate from, LocalDate to) {
        List<Map<String, Object>> r = rows(sql, scope, from, to);
        return r.isEmpty() ? Map.of() : r.get(0);
    }
}
