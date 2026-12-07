package com.salesflow.service;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AttachmentContentCheckTest {
    @Test
    void contentMustMatchExtension() {
        assertTrue(AttachmentService.contentMatches("pdf", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII)));
        assertFalse(AttachmentService.contentMatches("pdf", "<html>".getBytes(StandardCharsets.US_ASCII)));
        assertTrue(AttachmentService.contentMatches("xlsx", new byte[]{'P', 'K', 3, 4, 0}));
        assertTrue(AttachmentService.contentMatches("txt", "plain text".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void executablesAreRejectedEvenWithSafeExtension() {
        assertFalse(AttachmentService.contentMatches("txt", new byte[]{'M', 'Z', 0, 0}));
        assertFalse(AttachmentService.contentMatches("pdf", new byte[]{0x7F, 'E', 'L', 'F'}));
        assertFalse(AttachmentService.contentMatches("csv", new byte[]{'a', 0, 'b'}));
    }
}
