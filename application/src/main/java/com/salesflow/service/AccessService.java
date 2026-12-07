package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.repository.StatsRepository.Scope;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/** Central, server-side record-level access rules. Admin: all; Manager: self + team; Executive: own records. */
@Service
public class AccessService {
    private final UserRepository users;
    private final LeadRepository leads;
    private final CustomerRepository customers;
    private final DealRepository deals;
    private final QuotationRepository quotations;
    private final TaskRepository tasks;

    public AccessService(UserRepository users, LeadRepository leads, CustomerRepository customers,
                         DealRepository deals, QuotationRepository quotations, TaskRepository tasks) {
        this.users = users; this.leads = leads; this.customers = customers;
        this.deals = deals; this.quotations = quotations; this.tasks = tasks;
    }

    public List<Long> visibleOwnerIds(User u) {
        if (u.isAdmin()) return users.findAll().stream().map(User::getId).toList();
        List<Long> ids = new ArrayList<>();
        ids.add(u.getId());
        if (u.isManager()) users.findByManagerId(u.getId()).forEach(x -> ids.add(x.getId()));
        return ids;
    }

    /** Scope for native reporting queries. */
    public Scope scope(User u) { return new Scope(visibleOwnerIds(u), u.isManagerOrAdmin()); }

    public List<User> teamMembers(User manager) { return users.findByManagerId(manager.getId()); }

    /** Users the given user may assign work to. */
    public List<User> assignableUsers(User u) {
        if (u.isAdmin()) return users.findByActiveTrueOrderByFullName().stream().filter(x -> !x.isAdmin()).toList();
        if (u.isManager()) {
            List<User> list = new ArrayList<>();
            list.add(u);
            teamMembers(u).stream().filter(User::isActive).forEach(list::add);
            return list;
        }
        return List.of(u);
    }

    public boolean ownerVisible(User u, User owner) {
        if (u.isAdmin()) return true;
        if (owner == null) return u.isManager();
        return visibleOwnerIds(u).contains(owner.getId());
    }

    /** Specification restricting rows to the owner relation visible to the user. */
    public <T> Specification<T> ownerSpec(User u, String attr) {
        if (u.isAdmin()) return (r, q, cb) -> cb.conjunction();
        List<Long> ids = visibleOwnerIds(u);
        boolean nullOk = u.isManager();
        return (r, q, cb) -> {
            Join<Object, Object> j = r.join(attr, JoinType.LEFT);
            Predicate in = j.get("id").in(ids);
            return nullOk ? cb.or(in, cb.isNull(j.get("id"))) : in;
        };
    }

    public boolean canAccessLead(User u, Lead l) {
        if (u.isAdmin()) return true;
        if (l.getOwner() == null) return u.isManager() || (l.getCreatedBy() != null && l.getCreatedBy().getId().equals(u.getId()));
        return ownerVisible(u, l.getOwner());
    }

    public boolean canAccessCustomer(User u, Customer c) { return ownerVisible(u, c.getOwner()); }
    public boolean canAccessDeal(User u, Deal d) { return ownerVisible(u, d.getOwner()); }

    public boolean canAccessQuotation(User u, Quotation q) {
        if (u.isAdmin()) return true;
        List<Long> ids = visibleOwnerIds(u);
        return (q.getCreatedBy() != null && ids.contains(q.getCreatedBy().getId()))
            || (q.getCustomer() != null && q.getCustomer().getOwner() != null && ids.contains(q.getCustomer().getOwner().getId()));
    }

    public boolean canAccessTask(User u, Task t) {
        if (u.isAdmin()) return true;
        List<Long> ids = visibleOwnerIds(u);
        return (t.getAssignedTo() != null && ids.contains(t.getAssignedTo().getId()))
            || (t.getCreatedBy() != null && ids.contains(t.getCreatedBy().getId()));
    }

    public boolean canAccess(User u, EntityType type, Long id) {
        if (type == null || id == null) return false;
        return switch (type) {
            case LEAD -> leads.findById(id).map(l -> canAccessLead(u, l)).orElse(false);
            case CUSTOMER -> customers.findById(id).map(c -> canAccessCustomer(u, c)).orElse(false);
            case DEAL -> deals.findById(id).map(d -> canAccessDeal(u, d)).orElse(false);
            case QUOTATION -> quotations.findById(id).map(q -> canAccessQuotation(u, q)).orElse(false);
            case TASK -> tasks.findById(id).map(t -> canAccessTask(u, t)).orElse(false);
        };
    }

    public void require(User u, EntityType type, Long id) {
        if (!canAccess(u, type, id)) throw new ForbiddenException("You do not have access to this record.");
    }

    public void requireManagerOrAdmin(User u) {
        if (!u.isManagerOrAdmin()) throw new ForbiddenException("This action is restricted to managers and administrators.");
    }

    /** Validates that the target owner may receive work from the actor; returns the resolved user. */
    public User resolveAssignee(User actor, Long ownerId, boolean requiredForExecutive) {
        if (ownerId == null) {
            if (actor.isExecutive() && requiredForExecutive) return actor;
            return null;
        }
        return assignableUsers(actor).stream().filter(x -> x.getId().equals(ownerId)).findFirst()
                .orElseThrow(() -> new ForbiddenException("You cannot assign work to that user."));
    }
}
