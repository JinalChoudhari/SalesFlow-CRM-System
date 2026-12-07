package com.salesflow.service;

import com.salesflow.model.*;
import com.salesflow.repository.AttachmentRepository;
import com.salesflow.util.FileNames;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Secure file attachments: allow-list, size limit, content sniffing, generated names, files kept outside the web root. */
@Service
public class AttachmentService {
    private static final Set<String> BLOCKED = Set.of("exe", "bat", "cmd", "com", "sh", "js", "jar", "html", "htm", "svg", "php", "jsp",
            "asp", "aspx", "msi", "dll", "ps1", "vbs", "py", "rb", "pl", "war", "scr", "lnk", "xml", "xhtml");
    private static final Map<String, String> MIME = Map.ofEntries(
            Map.entry("pdf", "application/pdf"), Map.entry("png", "image/png"), Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"),
            Map.entry("doc", "application/msword"), Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xls", "application/vnd.ms-excel"), Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("csv", "text/csv"), Map.entry("txt", "text/plain"));

    private final AttachmentRepository repo;
    private final AccessService access;
    private final AuditService audit;
    private final CommunicationService comms;
    private final SettingsService settings;
    private final DealService dealService;
    private final Path base;

    public AttachmentService(AttachmentRepository repo, AccessService access, AuditService audit, CommunicationService comms,
                             SettingsService settings, DealService dealService, @Value("${app.storage-dir}") String storageDir) {
        this.repo = repo; this.access = access; this.audit = audit; this.comms = comms; this.settings = settings; this.dealService = dealService;
        this.base = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    public List<Attachment> forEntity(EntityType type, Long id) { return repo.findByRelatedEntityTypeAndRelatedEntityIdOrderByCreatedAtDesc(type, id); }

    @Transactional
    public Attachment upload(User me, MultipartFile file, EntityType type, Long entityId) {
        access.require(me, type, entityId);
        if (file == null || file.isEmpty()) throw new BusinessException("Choose a file to upload.");
        if (file.getSize() > settings.maxUploadBytes()) throw new BusinessException("The file exceeds the maximum size of " + (settings.maxUploadBytes() / 1024 / 1024) + " MB.");
        String display = FileNames.safeDisplayName(file.getOriginalFilename());
        String ext = FileNames.extension(display);
        if (ext.isEmpty() || BLOCKED.contains(ext) || !settings.allowedExtensions().contains(ext) || !MIME.containsKey(ext)) {
            throw new BusinessException("This file type is not allowed. Allowed: " + String.join(", ", settings.allowedExtensions()) + ".");
        }
        try {
            byte[] head;
            try (InputStream in = file.getInputStream()) { head = in.readNBytes(4096); }
            if (!contentMatches(ext, head)) throw new BusinessException("The file content does not match its extension.");
            Files.createDirectories(base);
            String storageName = UUID.randomUUID() + "." + ext;
            Path target = base.resolve(storageName).normalize();
            if (!target.startsWith(base)) throw new BusinessException("Invalid file name.");
            try (InputStream in = file.getInputStream()) { Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING); }
            Attachment a = new Attachment();
            a.setOriginalName(display); a.setStorageName(storageName); a.setStoragePath(storageName);
            a.setContentType(MIME.get(ext)); a.setFileSize(file.getSize()); a.setUploadedBy(me);
            a.setRelatedEntityType(type); a.setRelatedEntityId(entityId); a.setCreatedAt(LocalDateTime.now());
            a = repo.save(a);
            audit.log(me, "ATTACH_UPLOAD", type.name(), entityId, "Uploaded " + display, "Size " + a.getFileSize() + " bytes");
            comms.system(type, entityId, "Attachment uploaded: " + display, null, me);
            if (type == EntityType.DEAL) dealService.touch(entityId);
            return a;
        } catch (IOException e) {
            throw new BusinessException("The file could not be stored.");
        }
    }

    private static boolean startsWith(byte[] b, int... sig) {
        if (b.length < sig.length) return false;
        for (int i = 0; i < sig.length; i++) if ((b[i] & 0xFF) != sig[i]) return false;
        return true;
    }

    static boolean contentMatches(String ext, byte[] head) {
        if (startsWith(head, 'M', 'Z') || startsWith(head, 0x7F, 'E', 'L', 'F') || startsWith(head, '#', '!')) return false;
        return switch (ext) {
            case "pdf" -> startsWith(head, '%', 'P', 'D', 'F');
            case "png" -> startsWith(head, 0x89, 'P', 'N', 'G');
            case "jpg", "jpeg" -> startsWith(head, 0xFF, 0xD8, 0xFF);
            case "docx", "xlsx" -> startsWith(head, 'P', 'K', 3, 4);
            case "doc", "xls" -> startsWith(head, 0xD0, 0xCF, 0x11, 0xE0);
            case "txt", "csv" -> { for (byte x : head) if (x == 0) yield false; yield true; }
            default -> false;
        };
    }

    public Attachment getAuthorised(User me, Long id) {
        Attachment a = repo.findById(id).orElseThrow(() -> new NotFoundException("Attachment not found."));
        access.require(me, a.getRelatedEntityType(), a.getRelatedEntityId());
        return a;
    }

    public Path pathOf(Attachment a) {
        Path p = base.resolve(a.getStorageName()).normalize();
        if (!p.startsWith(base) || !Files.isRegularFile(p)) throw new NotFoundException("The stored file is missing.");
        return p;
    }

    @Transactional
    public void delete(User me, Long id) {
        Attachment a = getAuthorised(me, id);
        boolean uploader = a.getUploadedBy() != null && a.getUploadedBy().getId().equals(me.getId());
        if (!uploader && !me.isManagerOrAdmin()) throw new ForbiddenException("Only the uploader, a manager or an admin can remove attachments.");
        try { Files.deleteIfExists(base.resolve(a.getStorageName()).normalize()); } catch (IOException ignored) { }
        repo.delete(a);
        audit.log(me, "ATTACH_DELETE", a.getRelatedEntityType().name(), a.getRelatedEntityId(), "Removed attachment " + a.getOriginalName());
        comms.system(a.getRelatedEntityType(), a.getRelatedEntityId(), "Attachment removed: " + a.getOriginalName(), null, me);
    }

    public Page<Attachment> listVisible(User me, Pageable p) {
        if (me.isAdmin()) return repo.findAllByOrderByCreatedAtDesc(p);
        List<Attachment> visible = repo.findTop500ByOrderByCreatedAtDesc().stream()
                .filter(a -> access.canAccess(me, a.getRelatedEntityType(), a.getRelatedEntityId())).toList();
        int from = (int) Math.min(p.getOffset(), visible.size());
        int to = Math.min(from + p.getPageSize(), visible.size());
        return new PageImpl<>(visible.subList(from, to), PageRequest.of(p.getPageNumber(), p.getPageSize()), visible.size());
    }
}
