package com.salesflow.controller;

import com.salesflow.model.*;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Adds manually recorded interactions (calls, emails, meetings, demos, notes) to a record's timeline. */
@Controller
@RequiredArgsConstructor
public class TimelineController {
    private final CurrentUser currentUser;
    private final AccessService access;
    private final CommunicationService comms;
    private final DealService dealService;
    private final AuditService audit;

    @PostMapping("/timeline")
    public String add(@RequestParam EntityType entityType, @RequestParam Long entityId, @RequestParam CommType type,
                      @RequestParam(required = false) String subject, @RequestParam(required = false) String notes, RedirectAttributes ra) {
        User me = currentUser.get();
        if (entityType == EntityType.TASK) throw new BusinessException("Interactions cannot be logged against this record type.");
        access.require(me, entityType, entityId);
        if (type == CommType.SYSTEM) throw new BusinessException("Choose a valid interaction type.");
        boolean noSubject = subject == null || subject.isBlank();
        boolean noNotes = notes == null || notes.isBlank();
        if (noSubject && noNotes) {
            ra.addFlashAttribute("error", "Enter a subject or some notes.");
            return "redirect:" + entityType.url(entityId);
        }
        comms.add(entityType, entityId, type, noSubject ? type.getLabel() : subject.trim(), noNotes ? null : notes.trim(), me);
        if (entityType == EntityType.DEAL) dealService.touch(entityId);
        audit.log(me, "INTERACTION", entityType.name(), entityId, "Logged " + type.getLabel().toLowerCase());
        ra.addFlashAttribute("success", type.getLabel() + " recorded.");
        return "redirect:" + entityType.url(entityId);
    }
}
