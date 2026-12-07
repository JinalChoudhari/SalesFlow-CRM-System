package com.salesflow.controller;

import com.salesflow.model.Attachment;
import com.salesflow.model.EntityType;
import com.salesflow.security.CurrentUser;
import com.salesflow.service.AttachmentService;
import com.salesflow.service.BusinessException;
import com.salesflow.util.FileNames;
import com.salesflow.util.Paging;
import java.nio.file.Path;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AttachmentController {
    private final CurrentUser currentUser;
    private final AttachmentService attachments;

    @GetMapping("/documents")
    public String documents(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", attachments.listVisible(currentUser.get(), Paging.of(page, "createdAt", "desc", Set.of("createdAt"), "createdAt")));
        return "documents/list";
    }

    @PostMapping("/attachments/upload")
    public String upload(@RequestParam EntityType entityType, @RequestParam Long entityId, @RequestParam("file") MultipartFile file, RedirectAttributes ra) {
        try {
            Attachment a = attachments.upload(currentUser.get(), file, entityType, entityId);
            ra.addFlashAttribute("success", "Uploaded " + a.getOriginalName() + ".");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:" + entityType.url(entityId);
    }

    private ResponseEntity<Resource> send(Long id, boolean inline) {
        Attachment a = attachments.getAuthorised(currentUser.get(), id);
        Path p = attachments.pathOf(a);
        boolean show = inline && a.isInlineViewable();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.getContentType() == null ? "application/octet-stream" : a.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, (show ? "inline" : "attachment") + "; filename=\"" + FileNames.headerSafe(a.getOriginalName()) + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; img-src 'self' data:; style-src 'unsafe-inline'; sandbox")
                .body(new FileSystemResource(p));
    }

    @GetMapping("/attachments/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) { return send(id, false); }

    @GetMapping("/attachments/{id}/view")
    public ResponseEntity<Resource> view(@PathVariable Long id) { return send(id, true); }

    @PostMapping("/attachments/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        Attachment a = attachments.getAuthorised(currentUser.get(), id);
        EntityType type = a.getRelatedEntityType();
        Long entityId = a.getRelatedEntityId();
        try {
            attachments.delete(currentUser.get(), id);
            ra.addFlashAttribute("success", "Attachment removed.");
        } catch (BusinessException e) { ra.addFlashAttribute("error", e.getMessage()); }
        return "redirect:" + type.url(entityId);
    }
}
