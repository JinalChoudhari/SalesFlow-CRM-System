package com.salesflow.service;

import com.salesflow.dto.DealFilter;
import com.salesflow.dto.DealForm;
import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.util.Normalizer;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DealService {
    private final DealRepository deals;
    private final CustomerRepository customers;
    private final LeadRepository leads;
    private final StageHistoryRepository history;
    private final AssignmentHistoryRepository assignments;
    private final AccessService access;
    private final AuditService audit;
    private final CommunicationService comms;
    private final NotificationService notifications;
    private final WorkflowService workflow;
    private final PipelineService pipeline;
    private final SettingsService settings;

    public Deal get(User me, Long id) {
        Deal d = deals.findById(id).orElseThrow(() -> new NotFoundException("Deal not found."));
        if (!access.canAccessDeal(me, d)) throw new ForbiddenException("You do not have access to this deal.");
        return d;
    }

    public Page<Deal> search(User me, DealFilter f, Pageable p) { return deals.findAll(spec(me, f), p); }
    public List<Deal> searchAll(User me, DealFilter f) { return deals.findAll(spec(me, f), Sort.by(Sort.Direction.DESC, "createdAt")); }

    private Specification<Deal> spec(User me, DealFilter f) {
        Specification<Deal> s = access.ownerSpec(me, "owner");
        if (f.getQ() != null && !f.getQ().isBlank()) {
            String like = "%" + f.getQ().trim().toLowerCase() + "%";
            s = s.and((r, q, cb) -> cb.or(cb.like(cb.lower(r.get("title")), like),
                    cb.like(cb.lower(r.get("customer").get("customerName")), like),
                    cb.like(cb.lower(r.get("customer").get("company")), like)));
        }
        if (f.getStage() != null && !f.getStage().isBlank()) s = s.and((r, q, cb) -> cb.equal(r.get("stage"), f.getStage()));
        if (f.getOwner() != null) s = s.and((r, q, cb) -> cb.equal(r.get("owner").get("id"), f.getOwner()));
        if (f.getCustomer() != null) s = s.and((r, q, cb) -> cb.equal(r.get("customer").get("id"), f.getCustomer()));
        if (f.getState() != null && !f.getState().isBlank()) {
            List<String> names = switch (f.getState()) {
                case "WON" -> pipeline.wonNames();
                case "LOST" -> pipeline.lostNames();
                default -> pipeline.openNames();
            };
            s = s.and((r, q, cb) -> r.get("stage").in(names));
        }
        return s;
    }

    /** Pipeline board: one column per active stage; closed columns show the last 60 days only. */
    public Map<PipelineStage, List<Deal>> board(User me) {
        List<PipelineStage> stages = pipeline.active();
        List<Deal> all = deals.findByOwnerIdInAndStageIn(access.visibleOwnerIds(me), stages.stream().map(PipelineStage::getName).toList());
        LocalDateTime cutoff = LocalDateTime.now().minusDays(60);
        Map<PipelineStage, List<Deal>> board = new LinkedHashMap<>();
        for (PipelineStage st : stages) {
            List<Deal> col = new ArrayList<>();
            for (Deal d : all) {
                if (!d.getStage().equals(st.getName())) continue;
                if (!st.isOpenStage() && d.getClosedAt() != null && d.getClosedAt().isBefore(cutoff)) continue;
                col.add(d);
            }
            col.sort(Comparator.comparing(Deal::getAmount, Comparator.nullsLast(Comparator.reverseOrder())));
            board.put(st, col);
        }
        return board;
    }

    public DealForm toForm(Deal d) {
        DealForm f = new DealForm();
        f.setTitle(d.getTitle()); f.setCustomerId(d.getCustomer().getId());
        f.setLeadId(d.getLead() == null ? null : d.getLead().getId());
        f.setOwnerId(d.getOwner().getId()); f.setAmount(d.getAmount()); f.setProbability(d.getProbability());
        f.setStage(d.getStage()); f.setExpectedCloseDate(d.getExpectedCloseDate()); f.setSource(d.getSource()); f.setNotes(d.getNotes());
        return f;
    }

    @Transactional
    public Deal create(User me, DealForm f) {
        Customer c = customers.findById(f.getCustomerId()).orElseThrow(() -> new NotFoundException("Customer not found."));
        if (!access.canAccessCustomer(me, c)) throw new ForbiddenException("You do not have access to that customer.");
        User owner = access.resolveAssignee(me, f.getOwnerId(), true);
        if (owner == null) owner = c.getOwner() != null ? c.getOwner() : me;
        PipelineStage stage = f.getStage() != null && !f.getStage().isBlank() ? pipeline.byName(f.getStage()) : pipeline.firstOpen();
        if (stage == null || !stage.isOpenStage()) throw new BusinessException("New deals must start in an open pipeline stage.");
        Deal d = new Deal();
        d.setTitle(Normalizer.text(f.getTitle()));
        d.setCustomer(c);
        if (f.getLeadId() != null) d.setLead(leads.findById(f.getLeadId()).filter(l -> access.canAccessLead(me, l)).orElse(null));
        d.setOwner(owner);
        d.setAmount(f.getAmount() == null ? BigDecimal.ZERO : f.getAmount());
        d.setStage(stage.getName());
        d.setProbability(me.isManagerOrAdmin() && f.getProbability() != null ? f.getProbability() : stage.getDefaultProbability());
        d.setExpectedCloseDate(f.getExpectedCloseDate());
        d.setSource(Normalizer.text(f.getSource()));
        d.setNotes(Normalizer.text(f.getNotes()));
        d.setCreatedBy(me);
        d.setLastActivityAt(LocalDateTime.now());
        d.setCreatedAt(LocalDateTime.now());
        d.setUpdatedAt(LocalDateTime.now());
        d = deals.save(d);
        recordStage(d, null, stage.getName(), me);
        audit.log(me, "DEAL_CREATE", "DEAL", d.getId(), "Created deal " + d.getTitle());
        comms.system(EntityType.DEAL, d.getId(), "Deal created", "Stage: " + stage.getName() + ", owner: " + owner.getFullName(), me);
        comms.system(EntityType.CUSTOMER, c.getId(), "Deal created: " + d.getTitle(), null, me);
        if (!owner.getId().equals(me.getId())) {
            notifications.notify(owner, "Deal assigned", "Deal \"" + d.getTitle() + "\" was assigned to you.", EntityType.DEAL, d.getId(), "DEAL_ASSIGNED:" + d.getId());
        }
        return d;
    }

    @Transactional
    public void update(User me, Long id, DealForm f) {
        Deal d = get(me, id);
        boolean closed = !pipeline.isOpen(d.getStage());
        String before = d.getTitle() + " | " + d.getAmount() + " | " + d.getProbability() + "% | " + d.getExpectedCloseDate();
        d.setTitle(Normalizer.text(f.getTitle()));
        if (!closed) {
            d.setAmount(f.getAmount() == null ? BigDecimal.ZERO : f.getAmount());
            d.setExpectedCloseDate(f.getExpectedCloseDate());
            // deal-level probability adjustment is a controlled privilege of managers/admins
            if (me.isManagerOrAdmin() && f.getProbability() != null) d.setProbability(f.getProbability());
        }
        d.setSource(Normalizer.text(f.getSource()));
        d.setNotes(Normalizer.text(f.getNotes()));
        touchEntity(d);
        deals.save(d);
        String after = d.getTitle() + " | " + d.getAmount() + " | " + d.getProbability() + "% | " + d.getExpectedCloseDate();
        audit.log(me, "DEAL_UPDATE", "DEAL", id, "Updated deal " + d.getTitle(), "Before: " + before + "\nAfter: " + after);
        comms.system(EntityType.DEAL, id, "Deal details updated", null, me);
    }

    @Transactional
    public void changeStage(User me, Long id, String stageName, String reason, BigDecimal finalValue) {
        Deal d = get(me, id);
        PipelineStage to = pipeline.byName(stageName);
        if (to == null || !to.isActive()) throw new BusinessException("Choose a valid pipeline stage.");
        PipelineStage from = pipeline.byName(d.getStage());
        if (from != null && to.getName().equals(from.getName())) return;
        if (from != null && !from.isOpenStage() && !me.isManagerOrAdmin()) {
            throw new ForbiddenException("Only a manager or admin can reopen a closed deal.");
        }
        if (to.isLost() && (reason == null || reason.isBlank())) throw new BusinessException("Record a reason when marking a deal as lost.");
        d.setStage(to.getName());
        d.setProbability(to.getDefaultProbability());
        if (to.isOpenStage()) {
            d.setClosedAt(null); d.setFinalValue(null); d.setOutcomeReason(null);
        } else {
            d.setClosedAt(LocalDateTime.now());
            d.setOutcomeReason(Normalizer.text(reason));
            if (to.isWon()) {
                BigDecimal fv = finalValue != null ? finalValue : d.getAmount();
                if (fv.signum() < 0) throw new BusinessException("Final value cannot be negative.");
                d.setFinalValue(fv);
            } else d.setFinalValue(null);
        }
        touchEntity(d);
        deals.save(d);
        StageHistory h = recordStage(d, from == null ? null : from.getName(), to.getName(), me);
        audit.log(me, "DEAL_STAGE", "DEAL", id, "Deal " + d.getTitle() + " moved to " + to.getName(), (from == null ? "-" : from.getName()) + " -> " + to.getName());
        comms.system(EntityType.DEAL, id, "Stage changed: " + (from == null ? "-" : from.getName()) + " → " + to.getName(),
                !to.isOpenStage() ? ("Outcome: " + (reason == null ? "" : reason) + (to.isWon() ? ", final value " + d.getFinalValue() : "")) : null, me);
        if (!d.getOwner().getId().equals(me.getId())) {
            notifications.notify(d.getOwner(), "Deal stage changed", "\"" + d.getTitle() + "\" moved to " + to.getName() + ".", EntityType.DEAL, id, null);
        }
        // Workflow: entering the proposal stage prompts the owner to prepare a quotation.
        if (to.isOpenStage() && to.getName().toLowerCase().contains("proposal")) {
            String key = "DEAL_PROPOSAL:" + h.getId();
            if (workflow.once("DEAL_PROPOSAL_STAGE", EntityType.DEAL, id, key, "Deal entered " + to.getName())) {
                notifications.notify(d.getOwner(), "Create or attach a quotation",
                        "\"" + d.getTitle() + "\" is in " + to.getName() + ". Create or attach a quotation.", EntityType.DEAL, id, key);
            }
        }
    }

    @Transactional
    public void reassign(User me, Long id, Long ownerId) {
        access.requireManagerOrAdmin(me);
        Deal d = get(me, id);
        User to = access.resolveAssignee(me, ownerId, false);
        if (to == null) throw new BusinessException("Choose a sales executive.");
        if (d.getOwner().getId().equals(to.getId())) throw new BusinessException("The deal is already owned by " + to.getFullName() + ".");
        User from = d.getOwner();
        d.setOwner(to);
        touchEntity(d);
        deals.save(d);
        AssignmentHistory h = new AssignmentHistory();
        h.setEntityType(EntityType.DEAL); h.setEntityId(id); h.setFromUser(from); h.setToUser(to); h.setAssignedBy(me); h.setAssignedAt(LocalDateTime.now());
        h = assignments.save(h);
        audit.log(me, "DEAL_ASSIGN", "DEAL", id, "Reassigned deal " + d.getTitle() + " to " + to.getFullName(), from.getFullName() + " -> " + to.getFullName());
        comms.system(EntityType.DEAL, id, "Reassigned to " + to.getFullName(), "Reassigned by " + me.getFullName(), me);
        notifications.notify(to, "Deal assigned", "Deal \"" + d.getTitle() + "\" was assigned to you by " + me.getFullName() + ".", EntityType.DEAL, id, "DEAL_ASSIGNED:" + h.getId());
    }

    private StageHistory recordStage(Deal d, String from, String to, User by) {
        StageHistory h = new StageHistory();
        h.setDeal(d); h.setFromStage(from); h.setToStage(to); h.setChangedBy(by); h.setChangedAt(LocalDateTime.now());
        return history.save(h);
    }

    private void touchEntity(Deal d) {
        d.setLastActivityAt(LocalDateTime.now());
        d.setInactive(false);
        d.setUpdatedAt(LocalDateTime.now());
    }

    /** Marks recent activity on a deal (clears the inactive flag). */
    @Transactional
    public void touch(Long dealId) {
        deals.findById(dealId).ifPresent(d -> { touchEntity(d); deals.save(d); });
    }

    /** Open deals the user may link work to (dropdowns). */
    public List<Deal> openDeals(User me) {
        List<Deal> list = deals.findByOwnerIdInAndStageIn(access.visibleOwnerIds(me), pipeline.openNames());
        list.sort(Comparator.comparing(Deal::getTitle, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public List<StageHistory> stageHistory(Long dealId) { return history.findByDealIdOrderByChangedAtDesc(dealId); }
    public List<Deal> forCustomer(Long customerId) { return deals.findByCustomerIdOrderByCreatedAtDesc(customerId); }
    public int inactivityDays() { return settings.inactivityDays(); }
}
