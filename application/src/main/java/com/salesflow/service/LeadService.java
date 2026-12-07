package com.salesflow.service;

import com.salesflow.dto.DealForm;
import com.salesflow.dto.LeadFilter;
import com.salesflow.dto.LeadForm;
import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.util.Normalizer;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LeadService {
    private final LeadRepository leads;
    private final CustomerRepository customers;
    private final LeadSourceRepository sources;
    private final AssignmentHistoryRepository assignments;
    private final AccessService access;
    private final AuditService audit;
    private final CommunicationService comms;
    private final NotificationService notifications;
    private final WorkflowService workflow;
    private final SettingsService settings;
    private final TaskService taskService;
    private final DealService dealService;

    public record ConvertResult(Customer customer, Deal deal) {}

    public Lead get(User me, Long id) {
        Lead l = leads.findById(id).orElseThrow(() -> new NotFoundException("Lead not found."));
        if (!access.canAccessLead(me, l)) throw new ForbiddenException("You do not have access to this lead.");
        return l;
    }

    public Page<Lead> search(User me, LeadFilter f, Pageable p) { return leads.findAll(spec(me, f), p); }

    public List<Lead> searchAll(User me, LeadFilter f) { return leads.findAll(spec(me, f), Sort.by(Sort.Direction.DESC, "createdAt")); }

    private Specification<Lead> spec(User me, LeadFilter f) {
        Specification<Lead> s = access.ownerSpec(me, "owner");
        if (f.getQ() != null && !f.getQ().isBlank()) {
            String like = "%" + f.getQ().trim().toLowerCase() + "%";
            String digits = f.getQ().replaceAll("\\D", "");
            s = s.and((r, q, cb) -> {
                List<jakarta.persistence.criteria.Predicate> ps = new ArrayList<>();
                ps.add(cb.like(cb.lower(r.get("leadName")), like));
                ps.add(cb.like(cb.lower(r.get("company")), like));
                ps.add(cb.like(cb.lower(r.get("email")), like));
                if (!digits.isEmpty()) ps.add(cb.like(r.get("phoneNormalized"), "%" + digits + "%"));
                return cb.or(ps.toArray(new jakarta.persistence.criteria.Predicate[0]));
            });
        }
        if (f.getStatus() != null) s = s.and((r, q, cb) -> cb.equal(r.get("status"), f.getStatus()));
        if (f.getPriority() != null) s = s.and((r, q, cb) -> cb.equal(r.get("priority"), f.getPriority()));
        if (f.getSource() != null) s = s.and((r, q, cb) -> cb.equal(r.get("source").get("id"), f.getSource()));
        if (f.getOwner() != null) s = s.and((r, q, cb) -> cb.equal(r.get("owner").get("id"), f.getOwner()));
        if (f.getFrom() != null) s = s.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.<LocalDateTime>get("createdAt"), f.getFrom().atStartOfDay()));
        if (f.getTo() != null) s = s.and((r, q, cb) -> cb.lessThan(r.<LocalDateTime>get("createdAt"), f.getTo().plusDays(1).atStartOfDay()));
        return s;
    }

    private void apply(Lead l, LeadForm f) {
        l.setLeadName(Normalizer.text(f.getLeadName()));
        l.setCompany(Normalizer.text(f.getCompany()));
        l.setEmail(Normalizer.text(f.getEmail()));
        l.setEmailNormalized(Normalizer.email(f.getEmail()));
        l.setPhone(Normalizer.text(f.getPhone()));
        l.setPhoneNormalized(Normalizer.phone(f.getPhone()));
        l.setSource(f.getSourceId() == null ? null : sources.findById(f.getSourceId()).orElse(null));
        l.setIndustry(Normalizer.text(f.getIndustry()));
        l.setLocation(Normalizer.text(f.getLocation()));
        l.setRequirement(Normalizer.text(f.getRequirement()));
        l.setBudget(f.getBudget());
        l.setPriority(f.getPriority() == null ? Priority.MEDIUM : f.getPriority());
        l.setNotes(Normalizer.text(f.getNotes()));
    }

    public LeadForm toForm(Lead l) {
        LeadForm f = new LeadForm();
        f.setLeadName(l.getLeadName()); f.setCompany(l.getCompany()); f.setEmail(l.getEmail()); f.setPhone(l.getPhone());
        f.setSourceId(l.getSource() == null ? null : l.getSource().getId()); f.setIndustry(l.getIndustry());
        f.setLocation(l.getLocation()); f.setRequirement(l.getRequirement()); f.setBudget(l.getBudget());
        f.setPriority(l.getPriority()); f.setNotes(l.getNotes());
        f.setOwnerId(l.getOwner() == null ? null : l.getOwner().getId());
        return f;
    }

    /** Creates a lead (duplicate checks are performed by the caller). */
    @Transactional
    public Lead create(User me, LeadForm f) {
        User owner = access.resolveAssignee(me, f.getOwnerId(), true);
        Lead l = new Lead();
        apply(l, f);
        l.setStatus(LeadStatus.NEW);
        l.setCreatedBy(me);
        l.setCreatedAt(LocalDateTime.now());
        l.setUpdatedAt(LocalDateTime.now());
        l = leads.save(l);
        audit.log(me, "LEAD_CREATE", "LEAD", l.getId(), "Created lead " + l.getLeadName());
        comms.system(EntityType.LEAD, l.getId(), "Lead created", "Created by " + me.getFullName(), me);
        if (owner != null) doAssign(l, owner, me);
        return l;
    }

    @Transactional
    public void update(User me, Long id, LeadForm f) {
        Lead l = get(me, id);
        String before = l.getLeadName() + " | " + l.getCompany() + " | " + l.getEmail() + " | " + l.getPhone() + " | " + l.getPriority() + " | " + l.getBudget();
        apply(l, f);
        l.setUpdatedAt(LocalDateTime.now());
        leads.save(l);
        String after = l.getLeadName() + " | " + l.getCompany() + " | " + l.getEmail() + " | " + l.getPhone() + " | " + l.getPriority() + " | " + l.getBudget();
        audit.log(me, "LEAD_UPDATE", "LEAD", id, "Updated lead " + l.getLeadName(), "Before: " + before + "\nAfter: " + after);
        comms.system(EntityType.LEAD, id, "Lead details updated", null, me);
    }

    @Transactional
    public void assign(User me, Long id, Long ownerId) {
        access.requireManagerOrAdmin(me);
        Lead l = get(me, id);
        if (ownerId == null) throw new BusinessException("Choose a sales executive.");
        User to = access.resolveAssignee(me, ownerId, false);
        if (l.getOwner() != null && l.getOwner().getId().equals(to.getId())) throw new BusinessException("The lead is already assigned to " + to.getFullName() + ".");
        doAssign(l, to, me);
    }

    private void doAssign(Lead l, User to, User by) {
        User from = l.getOwner();
        l.setOwner(to);
        l.setAssignedBy(by);
        l.setUpdatedAt(LocalDateTime.now());
        leads.save(l);
        AssignmentHistory h = new AssignmentHistory();
        h.setEntityType(EntityType.LEAD); h.setEntityId(l.getId()); h.setFromUser(from); h.setToUser(to);
        h.setAssignedBy(by); h.setAssignedAt(LocalDateTime.now());
        h = assignments.save(h);
        audit.log(by, "LEAD_ASSIGN", "LEAD", l.getId(), "Assigned lead " + l.getLeadName() + " to " + to.getFullName(),
                "From: " + (from == null ? "unassigned" : from.getFullName()) + " To: " + to.getFullName());
        comms.system(EntityType.LEAD, l.getId(), "Assigned to " + to.getFullName(), "Assigned by " + by.getFullName(), by);
        String key = "LEAD_ASSIGNED:" + h.getId();
        if (workflow.once("LEAD_ASSIGNED", EntityType.LEAD, l.getId(), key, "Lead assigned to " + to.getFullName())) {
            if (!to.getId().equals(by.getId())) {
                notifications.notify(to, "New lead assigned", "Lead \"" + l.getLeadName() + "\" was assigned to you by " + by.getFullName() + ".",
                        EntityType.LEAD, l.getId(), key);
            }
            taskService.createSystemTask("Initial follow-up: " + l.getLeadName(), "Phone Call", EntityType.LEAD, l.getId(), to, by,
                    LocalDate.now().plusDays(1).atTime(10, 0), l.getPriority(), "Automatically created when the lead was assigned.");
        }
    }

    public List<LeadStatus> allowedNext(LeadStatus from) {
        List<LeadStatus> list = settings.leadTransitions().getOrDefault(from, List.of());
        return list.stream().filter(s -> s != LeadStatus.CONVERTED).toList();
    }

    @Transactional
    public void changeStatus(User me, Long id, LeadStatus to, String note) {
        Lead l = get(me, id);
        if (to == LeadStatus.CONVERTED) throw new BusinessException("Use \"Convert to customer\" to convert a lead.");
        if (!allowedNext(l.getStatus()).contains(to)) {
            throw new BusinessException("A lead cannot move from " + l.getStatus().getLabel() + " to " + to.getLabel() + ".");
        }
        LeadStatus from = l.getStatus();
        l.setStatus(to);
        l.setUpdatedAt(LocalDateTime.now());
        leads.save(l);
        audit.log(me, "LEAD_STATUS", "LEAD", id, "Lead " + l.getLeadName() + " moved to " + to.getLabel(), from.getLabel() + " -> " + to.getLabel());
        comms.system(EntityType.LEAD, id, "Status changed: " + from.getLabel() + " → " + to.getLabel(), Normalizer.text(note), me);
        if (l.getOwner() != null && !l.getOwner().getId().equals(me.getId())) {
            notifications.notify(l.getOwner(), "Lead status changed", "\"" + l.getLeadName() + "\" is now " + to.getLabel() + ".", EntityType.LEAD, id, null);
        }
    }

    @Transactional
    public ConvertResult convert(User me, Long id, Long existingCustomerId, boolean createDeal, String dealTitle,
                                 BigDecimal amount, LocalDate expectedClose) {
        Lead l = get(me, id);
        if (l.getStatus() == LeadStatus.CONVERTED) throw new BusinessException("This lead has already been converted.");
        if (l.getStatus() != LeadStatus.QUALIFIED && l.getStatus() != LeadStatus.PROPOSAL_NEGOTIATION) {
            throw new BusinessException("Only qualified leads can be converted.");
        }
        Customer c;
        if (existingCustomerId != null) {
            c = customers.findById(existingCustomerId).orElseThrow(() -> new NotFoundException("Customer not found."));
            if (!access.canAccessCustomer(me, c)) throw new ForbiddenException("You do not have access to that customer.");
        } else {
            c = new Customer();
            c.setCustomerName(l.getLeadName()); c.setCompany(l.getCompany()); c.setEmail(l.getEmail());
            c.setEmailNormalized(l.getEmailNormalized()); c.setPhone(l.getPhone()); c.setPhoneNormalized(l.getPhoneNormalized());
            c.setIndustry(l.getIndustry()); c.setAddress(l.getLocation());
            c.setRequirements(l.getRequirement()); c.setNotes(l.getNotes());
            c.setStatus(CustomerStatus.NEW);
            c.setOwner(l.getOwner() != null ? l.getOwner() : me);
            c.setCreatedBy(me);
            c.setCreatedAt(LocalDateTime.now()); c.setUpdatedAt(LocalDateTime.now());
            c = customers.save(c);
            audit.log(me, "CUSTOMER_CREATE", "CUSTOMER", c.getId(), "Created customer " + c.getCustomerName() + " from lead");
            comms.system(EntityType.CUSTOMER, c.getId(), "Customer created from lead", "Original lead: " + l.getLeadName(), me);
        }
        l.setStatus(LeadStatus.CONVERTED);
        l.setConvertedCustomer(c);
        l.setConvertedAt(LocalDateTime.now());
        l.setUpdatedAt(LocalDateTime.now());
        leads.save(l);
        audit.log(me, "LEAD_CONVERT", "LEAD", id, "Converted lead " + l.getLeadName() + " to customer " + c.getCustomerName());
        comms.system(EntityType.LEAD, id, "Converted to customer " + c.getCustomerName(), "The lead record is retained for traceability.", me);
        Deal d = null;
        if (createDeal) {
            DealForm df = new DealForm();
            df.setTitle(dealTitle != null && !dealTitle.isBlank() ? dealTitle : "Deal - " + (l.getCompany() != null ? l.getCompany() : l.getLeadName()));
            df.setCustomerId(c.getId());
            df.setLeadId(l.getId());
            df.setOwnerId(l.getOwner() != null ? l.getOwner().getId() : me.getId());
            df.setAmount(amount != null ? amount : (l.getBudget() != null ? l.getBudget() : BigDecimal.ZERO));
            df.setExpectedCloseDate(expectedClose);
            df.setSource(l.getSource() == null ? null : l.getSource().getSourceName());
            d = dealService.create(me, df);
        }
        return new ConvertResult(c, d);
    }

    public List<Lead> forCustomer(Long customerId) { return leads.findByConvertedCustomerId(customerId); }
}
