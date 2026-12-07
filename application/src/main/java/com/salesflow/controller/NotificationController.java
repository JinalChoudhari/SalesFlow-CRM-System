package com.salesflow.controller;

import com.salesflow.model.Notification;
import com.salesflow.model.User;
import com.salesflow.repository.NotificationRepository;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.NotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final CurrentUser currentUser;
    private final NotificationRepository notifications;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "all") String filter, Model model) {
        User me = currentUser.get();
        var pr = PageRequest.of(Math.max(0, page), 20);
        model.addAttribute("page", "unread".equals(filter) ? notifications.findByUserIdAndReadFalseOrderByCreatedAtDesc(me.getId(), pr)
                : notifications.findByUserIdOrderByCreatedAtDesc(me.getId(), pr));
        model.addAttribute("filter", filter);
        return "notifications/list";
    }

    /** Marks one notification as read and opens the related record. */
    @PostMapping("/{id}/read")
    @Transactional
    public String read(@PathVariable Long id, @RequestParam(defaultValue = "open") String then) {
        User me = currentUser.get();
        Notification n = notifications.findById(id).orElseThrow(() -> new NotFoundException("Notification not found."));
        if (!n.getUser().getId().equals(me.getId())) throw new NotFoundException("Notification not found.");
        n.setRead(true);
        notifications.save(n);
        return "redirect:" + ("open".equals(then) ? n.getLink() : "/notifications");
    }

    @PostMapping("/read-all")
    @Transactional
    public String readAll(RedirectAttributes ra) {
        User me = currentUser.get();
        List<Notification> unread = notifications.findByUserIdAndReadFalse(me.getId());
        unread.forEach(n -> n.setRead(true));
        notifications.saveAll(unread);
        ra.addFlashAttribute("success", "All notifications marked as read.");
        return "redirect:/notifications";
    }
}
