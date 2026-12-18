package com.freelanceflow.repository;

import com.freelanceflow.model.Client;
import com.freelanceflow.model.Invoice;
import com.freelanceflow.model.Payment;
import com.freelanceflow.testsupport.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentRepositoryTest {
    private PaymentRepository repo;
    private int invoiceId;

    @BeforeEach
    void setUp() {
        JdbcTemplate jdbc = TestDb.newJdbc();
        Client c = new Client();
        c.setName("Budi");
        int clientId = new ClientRepository(jdbc).save(c).getId();
        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-1");
        inv.setClientId(clientId);
        inv.setIssueDate(LocalDate.now());
        inv.setDueDate(LocalDate.now().plusDays(7));
        inv.setStatus("TERKIRIM");
        invoiceId = new InvoiceRepository(jdbc).save(inv).getId();
        repo = new PaymentRepository(jdbc);
    }

    private Payment save(String amount, LocalDate paidAt) {
        Payment p = new Payment();
        p.setInvoiceId(invoiceId);
        p.setAmount(new BigDecimal(amount));
        p.setPaidAt(paidAt);
        p.setMethod("TRANSFER");
        p.setNote("DP");
        return repo.save(p);
    }

    @Test
    void saveAssignsIdAndIsQueryable() {
        Payment saved = save("100", LocalDate.of(2026, 1, 5));
        assertNotNull(saved.getId());
        Payment found = repo.findByInvoice(invoiceId).get(0);
        assertEquals("INV-1", found.getInvoiceNumber());
        assertEquals(invoiceId, found.getInvoiceId());
        assertEquals(0, new BigDecimal("100").compareTo(found.getAmount()));
        assertEquals(LocalDate.of(2026, 1, 5), found.getPaidAt());
        assertEquals("TRANSFER", found.getMethod());
        assertEquals("DP", found.getNote());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void findByInvoiceIsNewestFirst() {
        save("10", LocalDate.of(2026, 1, 1));
        save("20", LocalDate.of(2026, 3, 1));
        List<Payment> list = repo.findByInvoice(invoiceId);
        assertEquals(2, list.size());
        assertEquals(LocalDate.of(2026, 3, 1), list.get(0).getPaidAt());
        assertTrue(repo.findByInvoice(invoiceId + 100).isEmpty());
    }

    @Test
    void findRecentHonoursLimit() {
        save("10", LocalDate.of(2026, 1, 1));
        save("20", LocalDate.of(2026, 2, 1));
        save("30", LocalDate.of(2026, 3, 1));
        assertEquals(2, repo.findRecent(2).size());
        assertEquals(3, repo.findRecent(10).size());
    }

    @Test
    void sumForInvoice() {
        assertEquals(0, BigDecimal.ZERO.compareTo(repo.sumForInvoice(invoiceId)));
        save("10", LocalDate.of(2026, 1, 1));
        save("15.50", LocalDate.of(2026, 2, 1));
        assertEquals(0, new BigDecimal("25.50").compareTo(repo.sumForInvoice(invoiceId)));
    }

    @Test
    void deleteRemovesPayment() {
        Payment saved = save("10", LocalDate.of(2026, 1, 1));
        repo.delete(saved.getId());
        assertTrue(repo.findByInvoice(invoiceId).isEmpty());
    }
}
