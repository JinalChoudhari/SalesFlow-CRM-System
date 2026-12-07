package com.salesflow.service;

import com.salesflow.dto.CustomerFilter;
import com.salesflow.dto.CustomerForm;
import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.util.Normalizer;
import java.math.BigDecimal;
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
public class CustomerService {
    private final CustomerRepository customers;
    private final DealRepository deals;
    private final CommunicationRepository commRepo;
    private final AccessService access;
    private final AuditService audit;
    private final CommunicationService comms;
    private final NotificationService notifications;
    private final PipelineService pipeline;
    private final SettingsService settings;

    public Customer get(User me, Long id) {
        Customer c = customers.findById(id).orElseThrow(() -> new NotFoundException("Customer not found."));
        if (!access.canAccessCustomer(me, c)) throw new ForbiddenException("You do not have access to this customer.");
        return c;
    }

    public Page<Customer> search(User me, CustomerFilter f, Pageable p) { return customers.findAll(spec(me, f), p); }
    public List<Customer> searchAll(User me, CustomerFilter f) { return customers.findAll(spec(me, f), Sort.by(Sort.Direction.DESC, "createdAt")); }

    /** Customers the user may pick in forms (dropdowns). */
    public List<Customer> pickable(User me) {
        return customers.findAll(access.<Customer>ownerSpec(me, "owner"), Sort.by("customerName"));
    }

    private Specification<Customer> spec(User me, CustomerFilter f) {
        Specification<Customer> s = access.ownerSpec(me, "owner");
        if (f.getQ() != null && !f.getQ().isBlank()) {
            String like = "%" + f.getQ().trim().toLowerCase() + "%";
            String digits = f.getQ().replaceAll("\\D", "");
            s = s.and((r, q, cb) -> {
                List<jakarta.persistence.criteria.Predicate> ps = new ArrayList<>();
                ps.add(cb.like(cb.lower(r.get("customerName")), like));
                ps.add(cb.like(cb.lower(r.get("company")), like));
                ps.add(cb.like(cb.lower(r.get("email")), like));
                if (!digits.isEmpty()) ps.add(cb.like(r.get("phoneNormalized"), "%" + digits + "%"));
                return cb.or(ps.toArray(new jakarta.persistence.criteria.Predicate[0]));
            });
        }
        if (f.getStatus() != null) s = s.and((r, q, cb) -> cb.equal(r.get("status"), f.getStatus()));
        if (f.getIndustry() != null && !f.getIndustry().isBlank()) s = s.and((r, q, cb) -> cb.equal(r.get("industry"), f.getIndustry()));
        if (f.getOwner() != null) s = s.and((r, q, cb) -> cb.equal(r.get("owner").get("id"), f.getOwner()));
        if (f.getFrom() != null) s = s.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.<LocalDateTime>get("createdAt"), f.getFrom().atStartOfDay()));
        if (f.getTo() != null) s = s.and((r, q, cb) -> cb.lessThan(r.<LocalDateTime>get("createdAt"), f.getTo().plusDays(1).atStartOfDay()));
        return s;
    }

    private void apply(Customer c, CustomerForm f) {
        c.setCustomerName(Normalizer.text(f.getCustomerName()));
        c.setCompany(Normalizer.text(f.getCompany()));
        c.setEmail(Normalizer.text(f.getEmail()));
        c.setEmailNormalized(Normalizer.email(f.getEmail()));
        c.setPhone(Normalizer.text(f.getPhone()));
        c.setPhoneNormalized(Normalizer.phone(f.getPhone()));
        c.setIndustry(Normalizer.text(f.getIndustry()));
        c.setAddress(Normalizer.text(f.getAddress()));
        c.setNotes(Normalizer.text(f.getNotes()));
        c.setPreferences(Normalizer.text(f.getPreferences()));
        c.setRequirements(Normalizer.text(f.getRequirements()));
    }

    public CustomerForm toForm(Customer c) {
        CustomerForm f = new CustomerForm();
        f.setCustomerName(c.getCustomerName()); f.setCompany(c.getCompany()); f.setEmail(c.getEmail()); f.setPhone(c.getPhone());
        f.setIndustry(c.getIndustry()); f.setAddress(c.getAddress()); f.setStatus(c.getStatus());
        f.setOwnerId(c.getOwner() == null ? null : c.getOwner().getId());
        f.setNotes(c.getNotes()); f.setPreferences(c.getPreferences()); f.setRequirements(c.getRequirements());
        return f;
    }

    /** Creates a customer (duplicate checks are performed by the caller). */
    @Transactional
    public Customer create(User me, CustomerForm f) {
        User owner = access.resolveAssignee(me, f.getOwnerId(), true);
        Customer c = new Customer();
        apply(c, f);
        c.setStatus(f.getStatus() == null ? CustomerStatus.NEW : f.getStatus());
        c.setOwner(owner != null ? owner : me);
        c.setCreatedBy(me);
        c.setCreatedAt(LocalDateTime.now());
        c.setUpdatedAt(LocalDateTime.now());
        c = customers.save(c);
        audit.log(me, "CUSTOMER_CREATE", "CUSTOMER", c.getId(), "Created customer " + c.getCustomerName());
        comms.system(EntityType.CUSTOMER, c.getId(), "Customer created", "Created by " + me.getFullName(), me);
        if (!c.getOwner().getId().equals(me.getId())) {
            notifications.notify(c.getOwner(), "Customer assigned", "Customer \"" + c.getCustomerName() + "\" was assigned to you.", EntityType.CUSTOMER, c.getId(), "CUSTOMER_ASSIGNED:" + c.getId());
        }
        return c;
    }

    @Transactional
    public void update(User me, Long id, CustomerForm f) {
        Customer c = get(me, id);
        String before = c.getCustomerName() + " | " + c.getCompany() + " | " + c.getEmail() + " | " + c.getPhone() + " | " + c.getStatus();
        apply(c, f);
        if (f.getStatus() != null) c.setStatus(f.getStatus());
        if (me.isManagerOrAdmin() && f.getOwnerId() != null && !f.getOwnerId().equals(c.getOwner() == null ? null : c.getOwner().getId())) {
            User to = access.resolveAssignee(me, f.getOwnerId(), false);
            c.setOwner(to);
            notifications.notify(to, "Customer assigned", "Customer \"" + c.getCustomerName() + "\" was assigned to you.", EntityType.CUSTOMER, id, "CUSTOMER_ASSIGNED:" + id + ":" + System.currentTimeMillis());
        }
        c.setUpdatedAt(LocalDateTime.now());
        customers.save(c);
        String after = c.getCustomerName() + " | " + c.getCompany() + " | " + c.getEmail() + " | " + c.getPhone() + " | " + c.getStatus();
        audit.log(me, "CUSTOMER_UPDATE", "CUSTOMER", id, "Updated customer " + c.getCustomerName(), "Before: " + before + "\nAfter: " + after);
        comms.system(EntityType.CUSTOMER, id, "Customer details updated", null, me);
    }

    /** Business rules (all thresholds are configurable settings). */
    public CustomerStatus classify(Customer c) {
        List<String> won = pipeline.wonNames();
        List<Deal> ds = deals.findByCustomerIdOrderByCreatedAtDesc(c.getId());
        int wins = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        LocalDateTime last = c.getCreatedAt();
        for (Deal d : ds) {
            if (won.contains(d.getStage())) { wins++; revenue = revenue.add(d.getFinalValue() != null ? d.getFinalValue() : d.getAmount()); }
            if (d.getLastActivityAt() != null && (last == null || d.getLastActivityAt().isAfter(last))) last = d.getLastActivityAt();
        }
        var comm = commRepo.findTopByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(EntityType.CUSTOMER, c.getId());
        if (comm.isPresent() && comm.get().getCreatedAt() != null && (last == null || comm.get().getCreatedAt().isAfter(last))) last = comm.get().getCreatedAt();
        LocalDateTime now = LocalDateTime.now();
        boolean isNew = c.getCreatedAt() != null && c.getCreatedAt().isAfter(now.minusDays(settings.getInt("customer.new_days", 30)));
        if (!isNew && last != null && last.isBefore(now.minusDays(settings.getInt("customer.inactive_days", 90)))) return CustomerStatus.INACTIVE;
        if (revenue.compareTo(settings.getDecimal("customer.high_value_threshold", new BigDecimal("500000"))) >= 0) return CustomerStatus.HIGH_VALUE;
        if (wins >= settings.getInt("customer.regular_min_wins", 3)) return CustomerStatus.REGULAR;
        if (isNew && wins == 0) return CustomerStatus.NEW;
        return CustomerStatus.ACTIVE;
    }

    /** Re-evaluates the status of every customer. @return number of customers whose status changed. */
    @Transactional
    public int reclassifyAll() {
        int changed = 0;
        for (Customer c : customers.findAll()) {
            CustomerStatus s = classify(c);
            if (s != c.getStatus()) { c.setStatus(s); customers.save(c); changed++; }
        }
        return changed;
    }
}
