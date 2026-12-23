package com.vinfast.domain.financial;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class FinancialServiceVndTest {

    @Test
    void formatVnd_formatsVietnameseDong() {
        String formatted = FinancialService.formatVnd(new BigDecimal("215000000"));
        assertTrue(formatted.endsWith("₫"), "Expected VND symbol, got: " + formatted);
        assertTrue(formatted.contains("215"), "Expected 215, got: " + formatted);
        assertFalse(formatted.contains("$"), "Must not contain USD symbol");
    }
}
