package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.repository.*;
import com.salesflow.util.Normalizer;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Duplicate lead/customer detection: a warning/review process, never an automatic merge. */
@Service
@RequiredArgsConstructor
public class DuplicateService {
    private final LeadRepository leads;
    private final CustomerRepository customers;
    private final DuplicateReviewRepository reviews;
    private final AccessService access;

    /** @param accessible whether the viewer may open the matched record (limits the details shown otherwise). */
    public record Match(EntityType type, Long id, String displayName, String company, String ownerName, String reason, boolean accessible) {}

    private static String mask(String s) {
        if (s == null || s.isBlank()) return "(hidden)";
        return s.substring(0, 1) + "***";
    }

    public List<Match> find(User me, EntityType candidateType, Long excludeId, String email, String phone, String company, String name) {
        String en = Normalizer.email(email);
        String pn = Normalizer.phone(phone);
        Map<String, Match> found = new LinkedHashMap<>();
        if (en != null) {
            leads.findByEmailNormalized(en).forEach(l -> add(found, me, candidateType, excludeId, l, "Same email address"));
            customers.findByEmailNormalized(en).forEach(c -> add(found, me, candidateType, excludeId, c, "Same email address"));
        }
        if (pn != null) {
            leads.findByPhoneNormalized(pn).forEach(l -> add(found, me, candidateType, excludeId, l, "Same phone number"));
            customers.findByPhoneNormalized(pn).forEach(c -> add(found, me, candidateType, excludeId, c, "Same phone number"));
        }
        if (company != null && !company.isBlank() && name != null && !name.isBlank()) {
            leads.findByCompanyIgnoreCaseAndLeadNameIgnoreCase(company.trim(), name.trim())
                    .forEach(l -> add(found, me, candidateType, excludeId, l, "Same company and contact name"));
            customers.findByCompanyIgnoreCaseAndCustomerNameIgnoreCase(company.trim(), name.trim())
                    .forEach(c -> add(found, me, candidateType, excludeId, c, "Same company and contact name"));
        }
        return new ArrayList<>(found.values());
    }

    private void add(Map<String, Match> found, User me, EntityType candidateType, Long excludeId, Object rec, String reason) {
        EntityType type; Long id; String name; String company; User owner; boolean ok;
        if (rec instanceof Lead l) {
            type = EntityType.LEAD; id = l.getId(); name = l.getLeadName(); company = l.getCompany(); owner = l.getOwner(); ok = access.canAccessLead(me, l);
        } else {
            Customer c = (Customer) rec;
            type = EntityType.CUSTOMER; id = c.getId(); name = c.getCustomerName(); company = c.getCompany(); owner = c.getOwner(); ok = access.canAccessCustomer(me, c);
        }
        if (type == candidateType && Objects.equals(id, excludeId)) return;
        String key = type + ":" + id;
        Match existing = found.get(key);
        if (existing != null) {
            if (!existing.reason().contains(reason)) {
                found.put(key, new Match(type, id, existing.displayName(), existing.company(), existing.ownerName(), existing.reason() + "; " + reason, ok));
            }
            return;
        }
        found.put(key, new Match(type, id, ok ? name : mask(name), ok ? company : null, owner == null ? "Unassigned" : owner.getFullName(), reason, ok));
    }

    @Transactional
    public void logReview(User me, EntityType candidateType, Long candidateId, List<Match> matches, String status, String note) {
        for (Match m : matches) {
            DuplicateReview r = new DuplicateReview();
            r.setEntityType(candidateType.name());
            r.setCandidateRecordId(candidateId);
            r.setMatchedType(m.type().name());
            r.setMatchedRecordId(m.id());
            r.setMatchReason(m.reason().length() > 200 ? m.reason().substring(0, 200) : m.reason());
            r.setReviewStatus(status);
            r.setReasonNote(note);
            r.setReviewedBy(me);
            r.setCreatedAt(LocalDateTime.now());
            reviews.save(r);
        }
    }
}
