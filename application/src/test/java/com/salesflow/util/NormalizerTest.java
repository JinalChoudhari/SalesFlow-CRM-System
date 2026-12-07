package com.salesflow.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NormalizerTest {
    @Test
    void normalisesEmailAndPhoneForDuplicateMatching() {
        assertEquals("foo@bar.com", Normalizer.email("  Foo@Bar.COM "));
        assertEquals("9890111001", Normalizer.phone("+91 98901-11001"));
        assertEquals("9890111001", Normalizer.phone("098901 11001"));
        assertNull(Normalizer.phone("abc"));
        assertNull(Normalizer.email("   "));
    }

    @Test
    void validatesFormats() {
        assertTrue(Normalizer.isValidEmail("a@b.co"));
        assertFalse(Normalizer.isValidEmail("a@b"));
        assertTrue(Normalizer.isValidPhone("+91 98901 11001"));
        assertFalse(Normalizer.isValidPhone("12"));
        assertFalse(Normalizer.isValidPhone("call me"));
    }
}
