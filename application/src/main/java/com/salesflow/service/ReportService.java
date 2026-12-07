package com.salesflow.service;

import com.salesflow.model.User;
import com.salesflow.repository.Sql;
import com.salesflow.repository.StatsRepository;
import com.salesflow.repository.StatsRepository.Scope;
import com.salesflow.util.Charts;
import com.salesflow.util.Fmt;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Builds the eight standard reports as generic sections (table + optional chart) used by HTML, CSV/Excel and PDF output. */
@Service
@RequiredArgsConstructor
public class ReportService {
    private final StatsRepository stats;
    private final AccessService access;
    private final ForecastService forecastService;
    private final TargetService targetService;
    private final Fmt fmt;

    public record Section(String title, List<String> headers, List<List<Object>> rows, Map<String, Object> chart, Set<Integer> moneyCols) {}
    public record ReportData(String key, String title, String description, LocalDate from, LocalDate to, Map<String, String> kpis, List<Section> sections) {}
    public record Meta(String key, String title, String description, String icon) {}

    public static final List<Meta> REPORTS = List.of(
            new Meta("leads", "Lead report", "Total leads, source-wise and status-wise leads, conversion rate.", "person-plus"),
            new Meta("customers", "Customer report", "New customers, active/inactive customers and segment summaries.", "people"),
            new Meta("deals", "Deal report", "Pipeline by stage, won/lost deals, deal value and loss reasons.", "kanban"),
            new Meta("revenue", "Revenue report", "Closed revenue by month, owner and team.", "currency-rupee"),
            new Meta("forecast", "Forecast report", "Open pipeline and weighted forecast with period filters.", "graph-up-arrow"),
            new Meta("activity", "Activity report", "Completed, pending and overdue follow-ups and tasks.", "check2-square"),
            new Meta("quotations", "Quotation report", "Quotations by status, value and date.", "file-earmark-text"),
            new Meta("team", "Team performance report", "Target versus achievement, conversion and closed revenue.", "trophy"));

    public static Meta meta(String key) {
        return REPORTS.stream().filter(m -> m.key().equals(key)).findFirst().orElseThrow(() -> new NotFoundException("Report not found."));
    }

    private static BigDecimal bd(Object o) { return TargetService.bd(o); }
    private static long lg(Object o) { return o == null ? 0 : ((Number) o).longValue(); }

    private static List<Object> r(Object... v) { return new ArrayList<>(Arrays.asList(v)); }

    private static String pct(long part, long total) {
        if (total == 0) return "0%";
        return BigDecimal.valueOf(part * 100.0 / total).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "%";
    }

    /** Two-column (label, count) section with a chart. */
    private Section countSection(String title, String header, String chartType, List<Map<String, Object>> rows) {
        List<List<Object>> table = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<Long> values = new ArrayList<>();
        for (Map<String, Object> m : rows) {
            table.add(r(Charts.pretty(m.get("k")), lg(m.get("n"))));
            labels.add(Charts.pretty(m.get("k")));
            values.add(lg(m.get("n")));
        }
        return new Section(title, List.of(header, "Count"), table, rows.isEmpty() ? null : Charts.simple(chartType, "Count", labels, values), Set.of());
    }

    private Section amountSection(String title, String header, String chartType, String valueKey, String valueHeader, List<Map<String, Object>> rows) {
        List<List<Object>> table = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();
        for (Map<String, Object> m : rows) {
            table.add(r(Charts.pretty(m.get("k")), lg(m.get("n")), bd(m.get(valueKey))));
            labels.add(Charts.pretty(m.get("k")));
            values.add(bd(m.get(valueKey)));
        }
        return new Section(title, List.of(header, "Count", valueHeader), table, rows.isEmpty() ? null : Charts.simple(chartType, valueHeader, labels, values), Set.of(2));
    }

    public ReportData build(User me, String key, LocalDate from, LocalDate to) {
        Meta meta = meta(key);
        Scope scope = access.scope(me);
        Map<String, String> kpis = new LinkedHashMap<>();
        List<Section> sections = new ArrayList<>();
        switch (key) {
            case "leads" -> {
                var byStatus = stats.rows(Sql.LEADS_BY_STATUS, scope, from, to);
                long total = byStatus.stream().mapToLong(m -> lg(m.get("n"))).sum();
                long converted = byStatus.stream().filter(m -> "CONVERTED".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                long lost = byStatus.stream().filter(m -> "LOST".equals(m.get("k")) || "DISQUALIFIED".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                kpis.put("Total leads", String.valueOf(total));
                kpis.put("Converted", String.valueOf(converted));
                kpis.put("Lost / disqualified", String.valueOf(lost));
                kpis.put("Conversion rate", pct(converted, total));
                sections.add(countSection("Leads by status", "Status", "doughnut", byStatus));
                var bySource = stats.rows(Sql.LEADS_BY_SOURCE, scope, from, to);
                List<List<Object>> t = new ArrayList<>();
                List<String> labels = new ArrayList<>(); List<Long> vals = new ArrayList<>();
                for (var m : bySource) {
                    t.add(r(m.get("k"), lg(m.get("n")), lg(m.get("converted")), pct(lg(m.get("converted")), lg(m.get("n")))));
                    labels.add(String.valueOf(m.get("k"))); vals.add(lg(m.get("n")));
                }
                sections.add(new Section("Leads by source", List.of("Source", "Leads", "Converted", "Conversion rate"), t,
                        bySource.isEmpty() ? null : Charts.simple("bar", "Leads", labels, vals), Set.of()));
                sections.add(countSection("Leads by priority", "Priority", "bar", stats.rows(Sql.LEADS_BY_PRIORITY, scope, from, to)));
            }
            case "customers" -> {
                var byStatus = stats.rows(Sql.CUSTOMERS_BY_STATUS, scope);
                long total = byStatus.stream().mapToLong(m -> lg(m.get("n"))).sum();
                var newByMonth = stats.rows(Sql.CUSTOMERS_NEW_BY_MONTH, scope, from, to);
                long newCount = newByMonth.stream().mapToLong(m -> lg(m.get("n"))).sum();
                long inactive = byStatus.stream().filter(m -> "INACTIVE".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                kpis.put("Total customers", String.valueOf(total));
                kpis.put("New in period", String.valueOf(newCount));
                kpis.put("Active (not inactive)", String.valueOf(total - inactive));
                kpis.put("Inactive", String.valueOf(inactive));
                sections.add(countSection("Customers by segment", "Status", "doughnut", byStatus));
                sections.add(countSection("Customers by industry", "Industry", "bar", stats.rows(Sql.CUSTOMERS_BY_INDUSTRY, scope)));
                sections.add(countSection("New customers per month", "Month", "line", newByMonth));
            }
            case "deals" -> {
                var byStage = stats.rows(Sql.DEALS_BY_STAGE, scope, from, to);
                List<List<Object>> t = new ArrayList<>();
                List<String> labels = new ArrayList<>(); List<BigDecimal> vals = new ArrayList<>();
                long totalDeals = 0; BigDecimal openValue = BigDecimal.ZERO;
                for (var m : byStage) {
                    t.add(r(m.get("k"), lg(m.get("n")), bd(m.get("amount")), "OPEN".equals(m.get("type")) ? bd(m.get("weighted")).setScale(2, RoundingMode.HALF_UP) : null));
                    labels.add(String.valueOf(m.get("k"))); vals.add(bd(m.get("amount")));
                    totalDeals += lg(m.get("n"));
                    if ("OPEN".equals(m.get("type"))) openValue = openValue.add(bd(m.get("amount")));
                }
                var wl = stats.rows(Sql.WON_LOST, scope, from, to);
                long won = wl.stream().filter(m -> "WON".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                long lost = wl.stream().filter(m -> "LOST".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                kpis.put("Deals created in period", String.valueOf(totalDeals));
                kpis.put("Open pipeline value (created in period)", fmt.moneyShort(openValue));
                kpis.put("Won (closed in period)", String.valueOf(won));
                kpis.put("Lost (closed in period)", String.valueOf(lost));
                kpis.put("Win rate", pct(won, won + lost));
                sections.add(new Section("Deals by stage (created in period)", List.of("Stage", "Deals", "Value", "Weighted value"), t,
                        byStage.isEmpty() ? null : Charts.simple("bar", "Value", labels, vals), Set.of(2, 3)));
                sections.add(amountSection("Won vs lost (closed in period)", "Outcome", "doughnut", "amount", "Value", wl));
                sections.add(amountSection("Loss reasons", "Reason", "bar", "amount", "Lost value", stats.rows(Sql.LOSS_REASONS, scope, from, to)));
            }
            case "revenue" -> {
                var total = stats.one(Sql.REVENUE_TOTAL, scope, from, to);
                long n = lg(total.get("n"));
                BigDecimal rev = bd(total.get("total"));
                kpis.put("Closed revenue", fmt.money(rev));
                kpis.put("Deals won", String.valueOf(n));
                kpis.put("Average deal value", n == 0 ? fmt.money(BigDecimal.ZERO) : fmt.money(rev.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP)));
                sections.add(revenueSection("Closed revenue by month", "Month", "line", stats.rows(Sql.REVENUE_BY_MONTH, scope, from, to)));
                sections.add(revenueSection("Closed revenue by owner", "Owner", "bar", stats.rows(Sql.REVENUE_BY_OWNER, scope, from, to)));
                sections.add(revenueSection("Closed revenue by team", "Team (manager)", "bar", stats.rows(Sql.REVENUE_BY_TEAM, scope, from, to)));
            }
            case "forecast" -> {
                var f = forecastService.build(me, from, to);
                kpis.put("Open pipeline", fmt.money(f.openPipeline()));
                kpis.put("Weighted forecast", fmt.money(f.weighted()));
                kpis.put("Won revenue (actual)", fmt.money(f.won()));
                kpis.put("Target", fmt.money(f.target()));
                kpis.put("Target gap (target - won)", fmt.money(f.targetGap()));
                sections.add(forecastSection("Forecast by stage", "Stage", f.byStage(), f.chart()));
                sections.add(forecastSection("Forecast by executive", "Executive", f.byOwner(), null));
                sections.add(forecastSection("Forecast by team", "Team (manager)", f.byTeam(), null));
                sections.add(forecastSection("Forecast by month", "Month", f.byMonth(), null));
            }
            case "activity" -> {
                var byStatus = stats.rows(Sql.TASKS_BY_STATUS, scope, from, to);
                long total = byStatus.stream().mapToLong(m -> lg(m.get("n"))).sum();
                long done = byStatus.stream().filter(m -> "COMPLETED".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                long pending = byStatus.stream().filter(m -> "PENDING".equals(m.get("k")) || "IN_PROGRESS".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                var overdue = stats.rows(Sql.TASKS_OVERDUE_BY_USER, scope, from, to);
                kpis.put("Activities due in period", String.valueOf(total));
                kpis.put("Completed", String.valueOf(done));
                kpis.put("Pending / in progress", String.valueOf(pending));
                kpis.put("Overdue right now (all dates)", String.valueOf(overdue.stream().mapToLong(m -> lg(m.get("n"))).sum()));
                sections.add(countSection("Activities by status", "Status", "doughnut", byStatus));
                sections.add(countSection("Activities by type", "Type", "bar", stats.rows(Sql.TASKS_BY_TYPE, scope, from, to)));
                sections.add(countSection("Overdue by user", "User", "bar", overdue));
            }
            case "quotations" -> {
                var byStatus = stats.rows(Sql.QUOTATIONS_BY_STATUS, scope, from, to);
                long total = byStatus.stream().mapToLong(m -> lg(m.get("n"))).sum();
                BigDecimal value = byStatus.stream().map(m -> bd(m.get("amount"))).reduce(BigDecimal.ZERO, BigDecimal::add);
                long acc = byStatus.stream().filter(m -> "ACCEPTED".equals(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                BigDecimal accVal = byStatus.stream().filter(m -> "ACCEPTED".equals(m.get("k"))).map(m -> bd(m.get("amount"))).reduce(BigDecimal.ZERO, BigDecimal::add);
                long decided = byStatus.stream().filter(m -> List.of("ACCEPTED", "REJECTED", "EXPIRED").contains(m.get("k"))).mapToLong(m -> lg(m.get("n"))).sum();
                kpis.put("Quotations issued", String.valueOf(total));
                kpis.put("Total value", fmt.money(value));
                kpis.put("Accepted value", fmt.money(accVal));
                kpis.put("Acceptance rate (of decided)", pct(acc, decided));
                sections.add(amountSection("Quotations by status", "Status", "doughnut", "amount", "Value", byStatus));
                sections.add(amountSection("Quotations by month", "Month", "bar", "amount", "Value", stats.rows(Sql.QUOTATIONS_BY_MONTH, scope, from, to)));
            }
            case "team" -> {
                var perf = stats.rows(Sql.EXEC_PERFORMANCE, scope, from, to);
                List<List<Object>> t = new ArrayList<>();
                List<String> labels = new ArrayList<>(); List<BigDecimal> rev = new ArrayList<>();
                BigDecimal totalRev = BigDecimal.ZERO; long totalWon = 0, totalLeads = 0, totalConv = 0;
                for (var m : perf) {
                    t.add(r(m.get("name"), lg(m.get("leads")), lg(m.get("contacted")), lg(m.get("converted")), pct(lg(m.get("converted")), lg(m.get("leads"))),
                            lg(m.get("won")), bd(m.get("revenue")), lg(m.get("open_deals")), bd(m.get("open_value")), lg(m.get("pending_tasks")), lg(m.get("overdue_tasks"))));
                    labels.add(String.valueOf(m.get("name"))); rev.add(bd(m.get("revenue")));
                    totalRev = totalRev.add(bd(m.get("revenue"))); totalWon += lg(m.get("won")); totalLeads += lg(m.get("leads")); totalConv += lg(m.get("converted"));
                }
                kpis.put("Closed revenue", fmt.money(totalRev));
                kpis.put("Deals won", String.valueOf(totalWon));
                kpis.put("Leads in period", String.valueOf(totalLeads));
                kpis.put("Lead conversion", pct(totalConv, totalLeads));
                sections.add(new Section("Performance by team member", List.of("Member", "Leads", "Contacted", "Converted", "Conversion", "Deals won", "Revenue", "Open deals", "Open pipeline", "Pending tasks", "Overdue tasks"),
                        t, perf.isEmpty() ? null : Charts.simple("bar", "Revenue", labels, rev), Set.of(6, 8)));
                List<List<Object>> tg = new ArrayList<>();
                for (var p : targetService.progress(me, from, to)) {
                    tg.add(r(p.target().getOwnerLabel(), p.target().getPeriodType(), p.target().getPeriodStart().toString() + " to " + p.target().getPeriodEnd(),
                            p.target().getTargetAmount(), p.achieved(), p.percent().stripTrailingZeros().toPlainString() + "%"));
                }
                sections.add(new Section("Target vs achievement", List.of("For", "Period type", "Period", "Target", "Achieved", "% achieved"), tg, null, Set.of(3, 4)));
            }
            default -> throw new NotFoundException("Report not found.");
        }
        return new ReportData(key, meta.title(), meta.description(), from, to, kpis, sections);
    }

    private Section revenueSection(String title, String header, String type, List<Map<String, Object>> rows) {
        return amountSection(title, header, type, "revenue", "Revenue", rows);
    }

    private Section forecastSection(String title, String header, List<Map<String, Object>> rows, Map<String, Object> chart) {
        List<List<Object>> t = new ArrayList<>();
        for (var m : rows) t.add(r(m.get("k"), lg(m.get("n")), bd(m.get("amount")), bd(m.get("weighted")).setScale(2, RoundingMode.HALF_UP)));
        return new Section(title, List.of(header, "Deals", "Open pipeline", "Weighted forecast"), t, chart, Set.of(2, 3));
    }

    /** Flattens a report into a single exportable table (KPIs, then every section). */
    public ExportService.Table toTable(ReportData d) {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(r("Period", d.from() + " to " + d.to()));
        rows.add(r("Generated", LocalDateTime.now().withNano(0).toString().replace('T', ' ')));
        d.kpis().forEach((k, v) -> rows.add(r(k, v)));
        for (Section s : d.sections()) {
            rows.add(r());
            rows.add(r(s.title()));
            rows.add(new ArrayList<>(s.headers()));
            rows.addAll(s.rows());
        }
        return new ExportService.Table(List.of(d.title()), rows);
    }
}
