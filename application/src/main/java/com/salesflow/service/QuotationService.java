package com.salesflow.service;

import com.salesflow.dto.QuotationForm;
import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.util.Normalizer;
import com.salesflow.util.QuotationCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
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
public class QuotationService {
    private final QuotationRepository quotations;
    private final CustomerRepository customers;
    private final DealRepository deals;
    private final ProductRepository products;
    private final NumberSequenceRepository sequences;
    private final AccessService access;
    private final AuditService audit;
    private final CommunicationService comms;
    private final NotificationService notifications;
    private final WorkflowService workflow;
    private final SettingsService settings;
    private final DealService dealService;

    private static final Map<QuotationStatus, List<QuotationStatus>> TRANSITIONS = Map.of(
            QuotationStatus.DRAFT, List.of(QuotationStatus.SENT),
            QuotationStatus.SENT, List.of(QuotationStatus.ACCEPTED, QuotationStatus.REJECTED, QuotationStatus.EXPIRED));

    public List<QuotationStatus> allowedNext(QuotationStatus s) { return TRANSITIONS.getOrDefault(s, List.of()); }

    public Quotation get(User me, Long id) {
        Quotation q = quotations.findById(id).orElseThrow(() -> new NotFoundException("Quotation not found."));
        if (!access.canAccessQuotation(me, q)) throw new ForbiddenException("You do not have access to this quotation.");
        return q;
    }

    public Page<Quotation> search(User me, String text, QuotationStatus status, Long customerId, LocalDate from, LocalDate to, Pageable p) {
        return quotations.findAll(spec(me, text, status, customerId, from, to), p);
    }

    public List<Quotation> searchAll(User me, String text, QuotationStatus status, Long customerId, LocalDate from, LocalDate to) {
        return quotations.findAll(spec(me, text, status, customerId, from, to), Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Specification<Quotation> spec(User me, String text, QuotationStatus status, Long customerId, LocalDate from, LocalDate to) {
        Specification<Quotation> s = (r, q, cb) -> cb.conjunction();
        if (!me.isAdmin()) {
            List<Long> ids = access.visibleOwnerIds(me);
            s = s.and((r, q, cb) -> cb.or(r.get("createdBy").get("id").in(ids), r.get("customer").get("owner").get("id").in(ids)));
        }
        if (text != null && !text.isBlank()) {
            String like = "%" + text.trim().toLowerCase() + "%";
            s = s.and((r, q, cb) -> cb.or(cb.like(cb.lower(r.get("quotationNumber")), like),
                    cb.like(cb.lower(r.get("customer").get("customerName")), like), cb.like(cb.lower(r.get("customer").get("company")), like)));
        }
        if (status != null) s = s.and((r, q, cb) -> cb.equal(r.get("status"), status));
        if (customerId != null) s = s.and((r, q, cb) -> cb.equal(r.get("customer").get("id"), customerId));
        if (from != null) s = s.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.<LocalDate>get("issueDate"), from));
        if (to != null) s = s.and((r, q, cb) -> cb.lessThanOrEqualTo(r.<LocalDate>get("issueDate"), to));
        return s;
    }

    public List<Quotation> forCustomer(Long customerId) { return quotations.findByCustomerIdOrderByCreatedAtDesc(customerId); }
    public List<Quotation> forDeal(Long dealId) { return quotations.findByDealIdOrderByCreatedAtDesc(dealId); }

    private String nextNumber() {
        String name = "QT-" + LocalDate.now().getYear();
        NumberSequence s = sequences.lockByName(name).orElseGet(() -> {
            NumberSequence n = new NumberSequence();
            n.setSeqName(name); n.setNextVal(1);
            return sequences.save(n);
        });
        long n = s.getNextVal();
        s.setNextVal(n + 1);
        sequences.save(s);
        return name + "-" + String.format("%04d", n);
    }

    public QuotationForm toForm(Quotation q) {
        QuotationForm f = new QuotationForm();
        f.setCustomerId(q.getCustomer().getId());
        f.setDealId(q.getDeal() == null ? null : q.getDeal().getId());
        f.setValidUntil(q.getValidUntil()); f.setTerms(q.getTerms()); f.setNotes(q.getNotes());
        f.setBillingDetails(q.getBillingDetails()); f.setContactDetails(q.getContactDetails());
        for (QuotationItem i : q.getItems()) {
            QuotationForm.LineForm l = new QuotationForm.LineForm();
            l.setProductId(i.getProduct() == null ? null : i.getProduct().getId());
            l.setQuantity(i.getQuantity()); l.setUnitPrice(i.getUnitPriceSnapshot()); l.setDiscountPercent(i.getDiscountPercent());
            f.getLines().add(l);
        }
        return f;
    }

    public QuotationForm blankForm(Long customerId, Long dealId) {
        QuotationForm f = new QuotationForm();
        f.setCustomerId(customerId); f.setDealId(dealId);
        f.setValidUntil(LocalDate.now().plusDays(settings.getInt("quotation.validity_days", 30)));
        f.setTerms(settings.get("quotation.default_terms", ""));
        f.getLines().add(new QuotationForm.LineForm());
        return f;
    }

    @Transactional
    public Quotation create(User me, QuotationForm f) {
        Quotation q = new Quotation();
        q.setQuotationNumber(nextNumber());
        q.setVersion(1);
        q.setCreatedBy(me);
        q.setStatus(QuotationStatus.DRAFT);
        q.setIssueDate(LocalDate.now());
        q.setCreatedAt(LocalDateTime.now());
        fill(me, q, f);
        q = quotations.save(q);
        audit.log(me, "QUOTATION_CREATE", "QUOTATION", q.getId(), "Created quotation " + q.getDisplayNumber(), "Total " + q.getGrandTotal());
        comms.system(EntityType.QUOTATION, q.getId(), "Quotation created", null, me);
        comms.system(EntityType.CUSTOMER, q.getCustomer().getId(), "Quotation " + q.getDisplayNumber() + " created", null, me);
        if (q.getDeal() != null) {
            comms.system(EntityType.DEAL, q.getDeal().getId(), "Quotation " + q.getDisplayNumber() + " created", null, me);
            dealService.touch(q.getDeal().getId());
        }
        return q;
    }

    @Transactional
    public Quotation update(User me, Long id, QuotationForm f) {
        Quotation q = get(me, id);
        if (q.getStatus() != QuotationStatus.DRAFT) throw new BusinessException("Only draft quotations can be edited. Create a new version instead.");
        fill(me, q, f);
        q = quotations.save(q);
        audit.log(me, "QUOTATION_UPDATE", "QUOTATION", id, "Updated quotation " + q.getDisplayNumber(), "Total " + q.getGrandTotal());
        comms.system(EntityType.QUOTATION, id, "Quotation edited", null, me);
        return q;
    }

    private void fill(User me, Quotation q, QuotationForm f) {
        Customer c = customers.findById(f.getCustomerId()).orElseThrow(() -> new NotFoundException("Customer not found."));
        if (!access.canAccessCustomer(me, c)) throw new ForbiddenException("You do not have access to that customer.");
        Deal d = null;
        if (f.getDealId() != null) {
            d = deals.findById(f.getDealId()).orElseThrow(() -> new NotFoundException("Deal not found."));
            if (!access.canAccessDeal(me, d)) throw new ForbiddenException("You do not have access to that deal.");
            if (!d.getCustomer().getId().equals(c.getId())) throw new BusinessException("The selected deal belongs to a different customer.");
        }
        if (f.getValidUntil().isBefore(LocalDate.now())) throw new BusinessException("The validity date cannot be in the past.");

        Map<Long, QuotationItem> existing = new HashMap<>();
        for (QuotationItem i : q.getItems()) if (i.getProduct() != null) existing.put(i.getProduct().getId(), i);

        List<QuotationItem> newItems = new ArrayList<>();
        List<QuotationCalculator.Line> calc = new ArrayList<>();
        int pos = 0;
        for (QuotationForm.LineForm l : f.getLines()) {
            if (l == null || l.getProductId() == null) continue;
            Product p = products.findById(l.getProductId()).orElseThrow(() -> new BusinessException("A selected product no longer exists."));
            QuotationItem prev = existing.get(p.getId());
            if (!p.isActive() && prev == null) throw new BusinessException("Product " + p.getSku() + " is deactivated and cannot be added to quotations.");
            BigDecimal qty = l.getQuantity();
            if (qty == null || qty.signum() <= 0) throw new BusinessException("Quantity must be greater than zero for " + p.getName() + ".");
            if (qty.scale() > 2) throw new BusinessException("Quantity can have at most two decimals.");
            BigDecimal price = l.getUnitPrice() != null ? l.getUnitPrice() : p.getUnitPrice();
            if (price.signum() < 0) throw new BusinessException("Unit price cannot be negative.");
            BigDecimal disc = l.getDiscountPercent() == null ? BigDecimal.ZERO : l.getDiscountPercent();
            if (disc.signum() < 0 || disc.compareTo(BigDecimal.valueOf(100)) > 0) throw new BusinessException("Discount must be between 0 and 100%.");
            QuotationItem it = new QuotationItem();
            it.setQuotation(q);
            it.setProduct(p);
            it.setSkuSnapshot(prev != null ? prev.getSkuSnapshot() : p.getSku());
            it.setNameSnapshot(prev != null ? prev.getNameSnapshot() : p.getName());
            it.setDescriptionSnapshot(prev != null ? prev.getDescriptionSnapshot() : trunc(p.getDescription(), 500));
            BigDecimal tax = prev != null ? prev.getTaxRate() : (p.getTaxRate() == null ? BigDecimal.ZERO : p.getTaxRate());
            it.setTaxRate(tax);
            it.setQuantity(qty);
            it.setUnitPriceSnapshot(price);
            it.setDiscountPercent(disc);
            it.setLinePosition(pos++);
            QuotationCalculator.Line line = new QuotationCalculator.Line(qty, price, disc, tax);
            it.setLineTotal(QuotationCalculator.line(line).total());
            newItems.add(it);
            calc.add(line);
        }
        if (newItems.isEmpty()) throw new BusinessException("Add at least one product to the quotation.");
        QuotationCalculator.Totals t = QuotationCalculator.total(calc);
        q.setCustomer(c);
        q.setDeal(d);
        q.setValidUntil(f.getValidUntil());
        q.setTerms(Normalizer.text(f.getTerms()));
        q.setNotes(Normalizer.text(f.getNotes()));
        q.setBillingDetails(Normalizer.text(f.getBillingDetails()));
        q.setContactDetails(Normalizer.text(f.getContactDetails()));
        q.setSubtotal(t.subtotal()); q.setDiscountTotal(t.discountTotal()); q.setTaxTotal(t.taxTotal()); q.setGrandTotal(t.grandTotal());
        q.setUpdatedAt(LocalDateTime.now());
        q.getItems().clear();
        q.getItems().addAll(newItems);
    }

    private static String trunc(String s, int n) { return s == null ? null : (s.length() > n ? s.substring(0, n) : s); }

    /** Creates a new editable version (same number, version + 1) copied from an existing quotation. */
    @Transactional
    public Quotation revise(User me, Long id) {
        Quotation old = get(me, id);
        int latest = quotations.findTopByQuotationNumberOrderByVersionDesc(old.getQuotationNumber()).map(Quotation::getVersion).orElse(old.getVersion());
        Quotation q = new Quotation();
        q.setQuotationNumber(old.getQuotationNumber());
        q.setVersion(latest + 1);
        q.setParentId(old.getId());
        q.setCustomer(old.getCustomer()); q.setDeal(old.getDeal()); q.setCreatedBy(me);
        q.setStatus(QuotationStatus.DRAFT);
        q.setIssueDate(LocalDate.now());
        q.setValidUntil(LocalDate.now().plusDays(settings.getInt("quotation.validity_days", 30)));
        q.setTerms(old.getTerms()); q.setNotes(old.getNotes()); q.setBillingDetails(old.getBillingDetails()); q.setContactDetails(old.getContactDetails());
        q.setSubtotal(old.getSubtotal()); q.setDiscountTotal(old.getDiscountTotal()); q.setTaxTotal(old.getTaxTotal()); q.setGrandTotal(old.getGrandTotal());
        q.setCreatedAt(LocalDateTime.now()); q.setUpdatedAt(LocalDateTime.now());
        for (QuotationItem i : old.getItems()) {
            QuotationItem n = new QuotationItem();
            n.setQuotation(q); n.setProduct(i.getProduct()); n.setSkuSnapshot(i.getSkuSnapshot()); n.setNameSnapshot(i.getNameSnapshot());
            n.setDescriptionSnapshot(i.getDescriptionSnapshot()); n.setQuantity(i.getQuantity()); n.setUnitPriceSnapshot(i.getUnitPriceSnapshot());
            n.setDiscountPercent(i.getDiscountPercent()); n.setTaxRate(i.getTaxRate()); n.setLineTotal(i.getLineTotal()); n.setLinePosition(i.getLinePosition());
            q.getItems().add(n);
        }
        q = quotations.save(q);
        audit.log(me, "QUOTATION_VERSION", "QUOTATION", q.getId(), "Created version " + q.getVersion() + " of " + q.getQuotationNumber());
        comms.system(EntityType.QUOTATION, q.getId(), "New version created from v" + old.getVersion(), null, me);
        return q;
    }

    @Transactional
    public void changeStatus(User me, Long id, QuotationStatus to) {
        Quotation q = get(me, id);
        if (!allowedNext(q.getStatus()).contains(to)) {
            throw new BusinessException("A quotation cannot move from " + q.getStatus().getLabel() + " to " + to.getLabel() + ".");
        }
        if (to == QuotationStatus.SENT) {
            if (q.getItems().isEmpty()) throw new BusinessException("Add products before sending.");
            if (q.getValidUntil().isBefore(LocalDate.now())) throw new BusinessException("The validity date has passed. Create a new version with a new date.");
            q.setSentAt(LocalDateTime.now());
        }
        QuotationStatus from = q.getStatus();
        q.setStatus(to);
        q.setUpdatedAt(LocalDateTime.now());
        quotations.save(q);
        afterStatusChange(me, q, from, to);
    }

    private void afterStatusChange(User actor, Quotation q, QuotationStatus from, QuotationStatus to) {
        audit.log(actor, "QUOTATION_STATUS", "QUOTATION", q.getId(), "Quotation " + q.getDisplayNumber() + " marked " + to.getLabel(), from.getLabel() + " -> " + to.getLabel());
        comms.system(EntityType.QUOTATION, q.getId(), "Status changed: " + from.getLabel() + " → " + to.getLabel(), null, actor);
        comms.system(EntityType.CUSTOMER, q.getCustomer().getId(), "Quotation " + q.getDisplayNumber() + " " + to.getLabel().toLowerCase(), null, actor);
        if (q.getDeal() != null) {
            comms.system(EntityType.DEAL, q.getDeal().getId(), "Quotation " + q.getDisplayNumber() + " " + to.getLabel().toLowerCase(), null, actor);
            dealService.touch(q.getDeal().getId());
        }
        if (to == QuotationStatus.ACCEPTED || to == QuotationStatus.REJECTED || to == QuotationStatus.EXPIRED) {
            String key = "QUOTATION_STATUS:" + q.getId() + ":" + to;
            if (workflow.once("QUOTATION_" + to, EntityType.QUOTATION, q.getId(), key, q.getDisplayNumber() + " " + to)) {
                String msg = "Quotation " + q.getDisplayNumber() + " for " + q.getCustomer().getCustomerName() + " is " + to.getLabel().toLowerCase() + ".";
                notifications.notify(q.getCreatedBy(), "Quotation " + to.getLabel().toLowerCase(), msg, EntityType.QUOTATION, q.getId(), key);
                if (q.getDeal() != null && !q.getDeal().getOwner().getId().equals(q.getCreatedBy().getId())) {
                    notifications.notify(q.getDeal().getOwner(), "Quotation " + to.getLabel().toLowerCase(), msg, EntityType.DEAL, q.getDeal().getId(), key);
                }
                if (to == QuotationStatus.ACCEPTED && q.getDeal() != null) {
                    notifications.notify(q.getDeal().getOwner(), "Confirm deal closure",
                            "Quotation accepted for \"" + q.getDeal().getTitle() + "\". Confirm the win when the business is ready.", EntityType.DEAL, q.getDeal().getId(), key + ":deal");
                }
            }
        }
    }

    @Transactional
    public void delete(User me, Long id) {
        Quotation q = get(me, id);
        if (q.getStatus() != QuotationStatus.DRAFT) throw new BusinessException("Only draft quotations can be deleted.");
        audit.log(me, "QUOTATION_DELETE", "QUOTATION", id, "Deleted draft quotation " + q.getDisplayNumber());
        quotations.delete(q);
    }

    /** Scheduled: SENT quotations past their validity date become EXPIRED. */
    @Transactional
    public int expireDue() {
        int n = 0;
        for (Quotation q : quotations.findByStatusAndValidUntilBefore(QuotationStatus.SENT, LocalDate.now())) {
            q.setStatus(QuotationStatus.EXPIRED);
            q.setUpdatedAt(LocalDateTime.now());
            quotations.save(q);
            afterStatusChange(null, q, QuotationStatus.SENT, QuotationStatus.EXPIRED);
            n++;
        }
        return n;
    }
}
