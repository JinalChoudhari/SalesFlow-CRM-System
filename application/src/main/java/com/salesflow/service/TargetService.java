package com.salesflow.service;

import com.salesflow.dto.TargetForm;
import com.salesflow.model.SalesTarget;
import com.salesflow.model.User;
import com.salesflow.repository.*;
import com.salesflow.util.Periods;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TargetService {
    private final SalesTargetRepository targets;
    private final UserRepository users;
    private final StatsRepository stats;
    private final AccessService access;
    private final AuditService audit;

    public record Progress(SalesTarget target, BigDecimal achieved, BigDecimal percent) {}

    static BigDecimal bd(Object o) {
        if (o == null) return BigDecimal.ZERO;
        if (o instanceof BigDecimal b) return b;
        return new BigDecimal(o.toString());
    }

    private boolean visible(User me, SalesTarget t) {
        if (me.isAdmin()) return true;
        List<Long> ids = access.visibleOwnerIds(me);
        if (t.getUser() != null) return ids.contains(t.getUser().getId());
        return t.getTeamManager() != null && ids.contains(t.getTeamManager().getId());
    }

    private List<Long> teamIds(User manager) {
        List<Long> ids = new ArrayList<>();
        ids.add(manager.getId());
        users.findByManagerId(manager.getId()).forEach(u -> ids.add(u.getId()));
        return ids;
    }

    public BigDecimal achieved(SalesTarget t) {
        List<Long> ids = t.getUser() != null ? List.of(t.getUser().getId()) : teamIds(t.getTeamManager());
        var row = stats.one(Sql.REVENUE_TOTAL, new StatsRepository.Scope(ids, false), t.getPeriodStart(), t.getPeriodEnd());
        return bd(row.get("total"));
    }

    private Progress progress(SalesTarget t) {
        BigDecimal a = achieved(t);
        BigDecimal pct = t.getTargetAmount().signum() == 0 ? BigDecimal.ZERO
                : a.multiply(BigDecimal.valueOf(100)).divide(t.getTargetAmount(), 1, RoundingMode.HALF_UP);
        return new Progress(t, a, pct);
    }

    /** Targets overlapping the period that the user may see, with achievement. */
    public List<Progress> progress(User me, LocalDate from, LocalDate to) {
        List<Progress> out = new ArrayList<>();
        for (SalesTarget t : targets.findByPeriodEndGreaterThanEqualAndPeriodStartLessThanEqual(from, to)) if (visible(me, t)) out.add(progress(t));
        return out;
    }

    public List<Progress> allProgress(User me) {
        List<Progress> out = new ArrayList<>();
        for (SalesTarget t : targets.findAllByOrderByPeriodStartDesc()) if (visible(me, t)) out.add(progress(t));
        return out;
    }

    /** Sum of visible targets overlapping the period (team and individual targets are added together). */
    public BigDecimal targetTotal(User me, LocalDate from, LocalDate to) {
        return progress(me, from, to).stream().map(p -> p.target().getTargetAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** The user's own personal targets in the period. */
    public List<Progress> personal(User me, LocalDate from, LocalDate to) {
        return progress(me, from, to).stream().filter(p -> p.target().getUser() != null && p.target().getUser().getId().equals(me.getId())).toList();
    }

    @Transactional
    public SalesTarget create(User me, TargetForm f) {
        access.requireManagerOrAdmin(me);
        String[] parts = f.getScope().split(":");
        if (parts.length != 2) throw new BusinessException("Choose who the target is for.");
        long id;
        try { id = Long.parseLong(parts[1]); } catch (NumberFormatException e) { throw new BusinessException("Choose who the target is for."); }
        SalesTarget t = new SalesTarget();
        if ("U".equals(parts[0])) {
            User u = users.findById(id).orElseThrow(() -> new NotFoundException("User not found."));
            if (!access.assignableUsers(me).stream().anyMatch(x -> x.getId().equals(u.getId()))) throw new ForbiddenException("You cannot set targets for that user.");
            t.setUser(u);
        } else if ("T".equals(parts[0])) {
            User m = users.findById(id).orElseThrow(() -> new NotFoundException("User not found."));
            if (!m.isManager() || (!me.isAdmin() && !m.getId().equals(me.getId()))) throw new ForbiddenException("You cannot set a team target for that manager.");
            t.setTeamManager(m);
        } else throw new BusinessException("Choose who the target is for.");
        boolean quarterly = "QUARTERLY".equals(f.getPeriodType());
        t.setPeriodType(quarterly ? "QUARTERLY" : "MONTHLY");
        t.setPeriodStart(quarterly ? Periods.quarterStart(f.getAnchorDate()) : Periods.monthStart(f.getAnchorDate()));
        t.setPeriodEnd(quarterly ? Periods.quarterEnd(f.getAnchorDate()) : Periods.monthEnd(f.getAnchorDate()));
        t.setTargetAmount(f.getTargetAmount());
        t.setCreatedBy(me);
        t.setCreatedAt(LocalDateTime.now());
        t = targets.save(t);
        audit.log(me, "TARGET_CREATE", "TARGET", t.getId(), "Set " + t.getPeriodType().toLowerCase() + " target for " + t.getOwnerLabel(),
                t.getPeriodStart() + " to " + t.getPeriodEnd() + ": " + t.getTargetAmount());
        return t;
    }

    @Transactional
    public void delete(User me, Long id) {
        access.requireManagerOrAdmin(me);
        SalesTarget t = targets.findById(id).orElseThrow(() -> new NotFoundException("Target not found."));
        if (!visible(me, t)) throw new ForbiddenException("You cannot remove this target.");
        audit.log(me, "TARGET_DELETE", "TARGET", id, "Removed target for " + t.getOwnerLabel());
        targets.delete(t);
    }
}
