package com.salesflow.service;

import com.salesflow.model.Deal;
import com.salesflow.model.User;
import com.salesflow.repository.Sql;
import com.salesflow.repository.StatsRepository;
import com.salesflow.repository.StatsRepository.Scope;
import com.salesflow.repository.DealRepository;
import com.salesflow.util.Charts;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Rule-based forecast: weighted value = amount x probability for open deals expected to close in the period. */
@Service
@RequiredArgsConstructor
public class ForecastService {
    private final StatsRepository stats;
    private final DealRepository deals;
    private final AccessService access;
    private final TargetService targetService;
    private final PipelineService pipeline;

    public static final String METHOD = "Weighted forecast = deal amount x win probability, summed over open (not Won/Lost) deals whose "
            + "expected close date falls in the selected period. Each deal has one close date, so it is never counted in two periods. "
            + "Won revenue is shown separately and is actual closed value (final value, by close date). All amounts are in the application currency.";

    public record Forecast(LocalDate from, LocalDate to, BigDecimal openPipeline, BigDecimal weighted, BigDecimal won, BigDecimal target,
                           BigDecimal targetGap, BigDecimal gapAfterForecast, long dealCount,
                           List<Map<String, Object>> byStage, List<Map<String, Object>> byOwner, List<Map<String, Object>> byTeam,
                           List<Map<String, Object>> byMonth, long undatedCount, BigDecimal undatedAmount, long pastDueCount, BigDecimal pastDueAmount,
                           List<Deal> staleDeals, List<Deal> undatedDeals, LocalDateTime generatedAt, Map<String, Object> chart) {}

    private static BigDecimal sum(List<Map<String, Object>> rows, String key) {
        BigDecimal t = BigDecimal.ZERO;
        for (Map<String, Object> r : rows) t = t.add(TargetService.bd(r.get(key)));
        return t;
    }

    public Forecast build(User me, LocalDate from, LocalDate to) {
        Scope scope = access.scope(me);
        List<Map<String, Object>> byStage = stats.rows(Sql.FC_BY_STAGE, scope, from, to);
        List<Map<String, Object>> byOwner = stats.rows(Sql.FC_BY_OWNER, scope, from, to);
        List<Map<String, Object>> byTeam = stats.rows(Sql.FC_BY_TEAM, scope, from, to);
        List<Map<String, Object>> byMonth = stats.rows(Sql.FC_BY_MONTH, scope, from, to);
        BigDecimal open = sum(byStage, "amount");
        BigDecimal weighted = sum(byStage, "weighted").setScale(2, java.math.RoundingMode.HALF_UP);
        long count = 0;
        for (Map<String, Object> r : byStage) count += ((Number) r.get("n")).longValue();
        BigDecimal won = TargetService.bd(stats.one(Sql.REVENUE_TOTAL, scope, from, to).get("total"));
        BigDecimal target = targetService.targetTotal(me, from, to);
        Map<String, Object> undated = stats.one(Sql.FC_UNDATED, scope, from, to);
        Map<String, Object> past = stats.one(Sql.FC_PAST_DUE, scope, from, to);
        List<Deal> stale = deals.findByOwnerIdInAndInactiveTrueAndStageInOrderByLastActivityAtAsc(scope.ids(), pipeline.openNames());
        List<Deal> noDate = deals.findByOwnerIdInAndStageIn(scope.ids(), pipeline.openNames()).stream().filter(d -> d.getExpectedCloseDate() == null).toList();
        List<String> labels = byMonth.stream().map(r -> String.valueOf(r.get("k"))).toList();
        Map<String, Object> chart = Charts.two("bar", "Open pipeline", byMonth.stream().map(r -> TargetService.bd(r.get("amount"))).toList(),
                "Weighted forecast", byMonth.stream().map(r -> TargetService.bd(r.get("weighted")).setScale(2, java.math.RoundingMode.HALF_UP)).toList(), labels);
        return new Forecast(from, to, open, weighted, won, target, target.subtract(won), target.subtract(won).subtract(weighted), count,
                byStage, byOwner, byTeam, byMonth, undated.isEmpty() ? 0 : ((Number) undated.get("n")).longValue(), TargetService.bd(undated.get("amount")),
                past.isEmpty() ? 0 : ((Number) past.get("n")).longValue(), TargetService.bd(past.get("amount")), stale, noDate, LocalDateTime.now(), chart);
    }
}
