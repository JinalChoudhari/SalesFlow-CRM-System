package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.repository.StatsRepository.Scope;
import com.salesflow.util.Charts;
import com.salesflow.util.Periods;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/** Builds the model for the three role-specific dashboards. */
@Service
@RequiredArgsConstructor
public class DashboardService {
    private final StatsRepository stats;
    private final AccessService access;
    private final TargetService targetService;
    private final ForecastService forecastService;
    private final PipelineService pipeline;
    private final LeadRepository leads;
    private final CustomerRepository customers;
    private final DealRepository deals;
    private final UserRepository users;
    private final TaskRepository tasks;
    private final CommunicationRepository comms;
    private final QuotationRepository quotations;
    private final AuditLogRepository auditLogs;
    private final SettingsService settings;

    private static BigDecimal bd(Object o) { return TargetService.bd(o); }
    private static long lg(Object o) { return o == null ? 0 : ((Number) o).longValue(); }

    private static long sumN(List<Map<String, Object>> rows, String... keys) {
        Set<String> set = new HashSet<>(Arrays.asList(keys));
        return rows.stream().filter(m -> keys.length == 0 || set.contains(String.valueOf(m.get("k")))).mapToLong(m -> lg(m.get("n"))).sum();
    }

    private static BigDecimal sumOf(List<Map<String, Object>> rows, String col) {
        return rows.stream().map(m -> bd(m.get(col))).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static Map<String, Object> countChart(String type, String label, List<Map<String, Object>> rows) {
        return Charts.simple(type, label, rows.stream().map(m -> Charts.pretty(m.get("k"))).toList(), rows.stream().map(m -> lg(m.get("n"))).toList());
    }

    private static Map<String, Object> valueChart(String type, String label, String col, List<Map<String, Object>> rows) {
        return Charts.simple(type, label, rows.stream().map(m -> Charts.pretty(m.get("k"))).toList(), rows.stream().map(m -> bd(m.get(col))).toList());
    }

    public Map<String, Object> build(User me) {
        if (me.isAdmin()) return admin(me);
        if (me.isManager()) return manager(me);
        return executive(me);
    }

    // ------------------------------------------------------------------ admin
    private Map<String, Object> admin(User me) {
        Map<String, Object> m = new LinkedHashMap<>();
        Scope scope = access.scope(me);
        LocalDate today = LocalDate.now();
        var byStatus = stats.rows(Sql.LEADS_BY_STATUS, scope);
        var pipe = stats.rows(Sql.PIPELINE_OPEN_BY_STAGE, scope);
        var wl = stats.rows(Sql.WON_LOST, scope);
        var rev = stats.rows(Sql.REVENUE_BY_MONTH, scope, today.minusMonths(5).withDayOfMonth(1), today);
        var revTotal = stats.one(Sql.REVENUE_TOTAL, scope, StatsRepository.EPOCH, StatsRepository.FAR);
        long totalLeads = leads.count();
        long converted = sumN(byStatus, "CONVERTED");
        m.put("totalUsers", users.count());
        m.put("activeUsers", users.countByActiveTrue());
        m.put("totalLeads", totalLeads);
        m.put("totalCustomers", customers.count());
        m.put("totalDeals", deals.count());
        m.put("pipelineValue", sumOf(pipe, "amount"));
        m.put("weightedValue", sumOf(pipe, "weighted"));
        m.put("closedRevenue", bd(revTotal.get("total")));
        m.put("converted", converted);
        m.put("conversionPct", totalLeads == 0 ? 0 : Math.round(converted * 1000.0 / totalLeads) / 10.0);
        m.put("won", wl.stream().filter(r -> "WON".equals(r.get("k"))).mapToLong(r -> lg(r.get("n"))).sum());
        m.put("lost", wl.stream().filter(r -> "LOST".equals(r.get("k"))).mapToLong(r -> lg(r.get("n"))).sum());
        m.put("performance", stats.rows(Sql.EXEC_PERFORMANCE, scope));
        m.put("recentActivity", auditLogs.findAll(PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "createdAt", "id"))).getContent());
        m.put("chartPipeline", valueChart("bar", "Open pipeline", "amount", pipe));
        m.put("chartLeads", countChart("doughnut", "Leads", byStatus));
        m.put("chartRevenue", valueChart("line", "Closed revenue", "revenue", rev));
        m.put("unassignedLeads", leads.countByOwnerIsNull());
        return m;
    }

    // ---------------------------------------------------------------- manager
    private Map<String, Object> manager(User me) {
        Map<String, Object> m = new LinkedHashMap<>();
        Scope scope = access.scope(me);
        List<Long> ids = scope.ids();
        LocalDate today = LocalDate.now();
        LocalDate ms = Periods.monthStart(today), me2 = Periods.monthEnd(today);
        var byStatus = stats.rows(Sql.LEADS_BY_STATUS, scope);
        var byPriority = stats.rows(Sql.LEADS_BY_PRIORITY, scope);
        var pipe = stats.rows(Sql.PIPELINE_OPEN_BY_STAGE, scope);
        var monthRevenue = bd(stats.one(Sql.REVENUE_TOTAL, scope, ms, me2).get("total"));
        BigDecimal monthTarget = targetService.targetTotal(me, ms, me2);
        var fc = forecastService.build(me, Periods.quarterStart(today), Periods.quarterEnd(today));
        m.put("leadsByStatus", byStatus);
        m.put("leadsByPriority", byPriority);
        m.put("totalLeads", sumN(byStatus));
        m.put("pipelineValue", sumOf(pipe, "amount"));
        m.put("pipelineByStage", pipe);
        m.put("monthTarget", monthTarget);
        m.put("monthAchieved", monthRevenue);
        m.put("monthPct", monthTarget.signum() == 0 ? BigDecimal.ZERO : monthRevenue.multiply(BigDecimal.valueOf(100)).divide(monthTarget, 1, java.math.RoundingMode.HALF_UP));
        m.put("forecast", fc);
        m.put("performance", stats.rows(Sql.EXEC_PERFORMANCE, scope, ms, me2));
        LocalDateTime now = LocalDateTime.now();
        m.put("overdueTasks", tasks.findByAssignedToIdInAndStatusInAndDueAtBeforeOrderByDueAt(ids, List.of(TaskStatus.PENDING, TaskStatus.IN_PROGRESS), now).stream().limit(8).toList());
        m.put("pendingTaskCount", tasks.findByAssignedToIdInAndStatusInAndDueAtBetweenOrderByDueAt(ids, List.of(TaskStatus.PENDING, TaskStatus.IN_PROGRESS), now, now.plusYears(5)).size());
        m.put("inactiveDeals", deals.findByOwnerIdInAndInactiveTrueAndStageInOrderByLastActivityAtAsc(ids, pipeline.openNames()).stream().limit(8).toList());
        m.put("recentActivity", comms.findTop10ByCreatedByIdInAndCommunicationTypeNotOrderByCreatedAtDesc(ids, CommType.SYSTEM));
        m.put("unassignedLeads", leads.findTop10ByOwnerIsNullOrderByCreatedAtDesc());
        m.put("assignable", access.assignableUsers(me));
        m.put("chartPipeline", valueChart("bar", "Open pipeline", "amount", pipe));
        m.put("chartLeads", countChart("doughnut", "Leads", byStatus));
        m.put("chartTarget", Charts.simple("bar", "Amount", List.of("Target", "Achieved", "Weighted forecast (quarter)"), List.of(monthTarget, monthRevenue, fc.weighted())));
        return m;
    }

    // -------------------------------------------------------------- executive
    private Map<String, Object> executive(User me) {
        Map<String, Object> m = new LinkedHashMap<>();
        Scope scope = access.scope(me);
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startToday = today.atStartOfDay(), endToday = today.plusDays(1).atStartOfDay();
        List<Long> mine = List.of(me.getId());
        List<TaskStatus> open = List.of(TaskStatus.PENDING, TaskStatus.IN_PROGRESS);
        var byStatus = stats.rows(Sql.LEADS_BY_STATUS, scope);
        var pipe = stats.rows(Sql.PIPELINE_OPEN_BY_STAGE, scope);
        m.put("myLeads", sumN(byStatus));
        m.put("myOpenLeads", sumN(byStatus, "NEW", "CONTACTED", "QUALIFIED", "PROPOSAL_NEGOTIATION"));
        m.put("myCustomers", customers.count(access.<Customer>ownerSpec(me, "owner")));
        m.put("myActiveDeals", sumN(pipe));
        m.put("pipelineValue", sumOf(pipe, "amount"));
        m.put("weightedValue", sumOf(pipe, "weighted"));
        m.put("todayTasks", tasks.findByAssignedToIdInAndStatusInAndDueAtBetweenOrderByDueAt(mine, open, startToday.isBefore(now) ? now : startToday, endToday));
        m.put("overdueTasks", tasks.findByAssignedToIdInAndStatusInAndDueAtBeforeOrderByDueAt(mine, open, now));
        m.put("upcomingTasks", tasks.findByAssignedToIdInAndStatusInAndDueAtBetweenOrderByDueAt(mine, open, endToday, endToday.plusDays(7)));
        var qs = stats.rows(Sql.QUOTATIONS_BY_STATUS, scope, today.minusYears(1), today);
        m.put("quotationStats", qs);
        m.put("myQuotations", quotations.findByCreatedByIdInOrderByCreatedAtDesc(mine).stream().limit(5).toList());
        LocalDate ms = Periods.monthStart(today), me2 = Periods.monthEnd(today);
        m.put("targets", targetService.personal(me, ms, me2));
        m.put("monthAchieved", bd(stats.one(Sql.REVENUE_TOTAL, scope, ms, me2).get("total")));
        m.put("recentInteractions", comms.findTop10ByCreatedByIdInAndCommunicationTypeNotOrderByCreatedAtDesc(mine, CommType.SYSTEM));
        m.put("chartPipeline", valueChart("bar", "My pipeline", "amount", pipe));
        m.put("chartLeads", countChart("doughnut", "My leads", byStatus));
        return m;
    }
}
