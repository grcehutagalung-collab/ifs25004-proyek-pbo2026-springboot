package com.freelanceflow.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceTest {

    private static Invoice invoice(String status, LocalDate due) {
        Invoice inv = new Invoice();
        inv.setStatus(status);
        inv.setDueDate(due);
        inv.setTotal(new BigDecimal("100"));
        return inv;
    }

    @Test
    void balanceIsTotalMinusPaid() {
        Invoice inv = invoice("SEBAGIAN", null);
        inv.setAmountPaid(new BigDecimal("30"));
        assertEquals(0, new BigDecimal("70").compareTo(inv.getBalance()));
    }

    @Test
    void balanceTreatsMissingPaymentAsZero() {
        Invoice inv = invoice("TERKIRIM", null);
        inv.setAmountPaid(null);
        assertEquals(0, new BigDecimal("100").compareTo(inv.getBalance()));
    }

    @Test
    void balanceNeverNegative() {
        Invoice inv = invoice("LUNAS", null);
        inv.setAmountPaid(new BigDecimal("150"));
        assertEquals(0, BigDecimal.ZERO.compareTo(inv.getBalance()));
    }

    @Test
    void notOverdueWithoutDueDate() {
        assertFalse(invoice("TERKIRIM", null).isOverdue());
    }

    @Test
    void notOverdueWhenDueDateInFuture() {
        assertFalse(invoice("TERKIRIM", LocalDate.now().plusDays(3)).isOverdue());
    }

    @Test
    void paidInvoiceIsNeverOverdue() {
        assertFalse(invoice("LUNAS", LocalDate.now().minusDays(3)).isOverdue());
    }

    @Test
    void draftInvoiceIsNeverOverdue() {
        assertFalse(invoice("DRAFT", LocalDate.now().minusDays(3)).isOverdue());
    }

    @Test
    void sentInvoicePastDueIsOverdue() {
        assertTrue(invoice("TERKIRIM", LocalDate.now().minusDays(3)).isOverdue());
    }

    @Test
    void effectiveStatusReflectsOverdue() {
        assertEquals("JATUH_TEMPO", invoice("TERKIRIM", LocalDate.now().minusDays(3)).getEffectiveStatus());
        assertEquals("TERKIRIM", invoice("TERKIRIM", LocalDate.now().plusDays(3)).getEffectiveStatus());
    }
}
