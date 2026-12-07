package com.salesflow.util;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FormattingAndSecurityHelpersTest {
    @Test
    void indianGrouping() {
        assertEquals("1,00,000.00", IndianFormat.number(new BigDecimal("100000"), 2));
        assertEquals("1,23,45,679", IndianFormat.number(new BigDecimal("12345678.5"), 0));
        assertEquals("-999.00", IndianFormat.number(new BigDecimal("-999"), 2));
    }

    @Test
    void csvFormulaInjectionIsNeutralised() {
        assertEquals("'=1+1", CsvSafe.cell("=1+1"));
        assertEquals("'@cmd", CsvSafe.cell("@cmd"));
        assertEquals("-5", CsvSafe.cell("-5"));
        assertEquals("", CsvSafe.cell(null));
    }

    @Test
    void passwordPolicy() {
        assertNull(PasswordPolicy.validate("Password@123"));
        assertNotNull(PasswordPolicy.validate("short"));
        assertNotNull(PasswordPolicy.validate("alllowercase1!"));
        assertNotNull(PasswordPolicy.validate("NoSpecial1234"));
    }

    @Test
    void fileNamesCannotTraversePaths() {
        assertEquals("passwd", FileNames.safeDisplayName("../../etc/passwd"));
        assertEquals("evil.pdf", FileNames.safeDisplayName("C:\\temp\\evil.pdf"));
        assertEquals("pdf", FileNames.extension("report.final.PDF"));
    }
}
