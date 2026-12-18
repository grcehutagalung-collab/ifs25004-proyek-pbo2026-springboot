package com.freelanceflow.repository;

import com.freelanceflow.model.Client;
import com.freelanceflow.model.Invoice;
import com.freelanceflow.model.InvoiceItem;
import com.freelanceflow.model.Project;
import com.freelanceflow.testsupport.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoiceRepositoryTest {
    private InvoiceRepository repo;
    private int clientId;
    private int projectId;

    @BeforeEach
    void setUp() {
        JdbcTemplate jdbc = TestDb.newJdbc();
        Client c = new Client();
        c.setName("Budi");
        clientId = new ClientRepository(jdbc).save(c).getId();
        Project p = new Project();
        p.setClientId(clientId);
        p.setName("Logo");
        p.setFeeTotal(BigDecimal.TEN);
        projectId = new ProjectRepository(jdbc).save(p).getId();
        repo = new InvoiceRepository(jdbc);
    }

    private Invoice save(String number, Integer project, String status, LocalDate due, String total, String paid) {
        Invoice inv = new Invoice();
        inv.setInvoiceNumber(number);
        inv.setClientId(clientId);
        inv.setProjectId(project);
        inv.setIssueDate(LocalDate.now().minusDays(30));
        inv.setDueDate(due);
        inv.setStatus(status);
        inv.setSubtotal(new BigDecimal(total));
        inv.setTotal(new BigDecimal(total));
        inv.setAmountPaid(new BigDecimal(paid));
        inv.setNotes("catatan");
        return repo.save(inv);
    }

    private void seedFour() {
        LocalDate past = LocalDate.now().minusDays(5);
        LocalDate future = LocalDate.now().plusDays(5);
        save("INV-A", null, "DRAFT", future, "50", "0");
        save("INV-B", projectId, "TERKIRIM", past, "100", "0");
        save("INV-C", null, "LUNAS", past, "200", "200");
        save("INV-D", null, "SEBAGIAN", past, "300", "100");
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "actual=" + actual);
    }

    @Test
    void insertWithoutProject() {
        Invoice saved = save("INV-1", null, "DRAFT", LocalDate.now().plusDays(7), "100", "0");
        Invoice found = repo.findById(saved.getId()).orElseThrow();
        assertEquals("INV-1", found.getInvoiceNumber());
        assertEquals("Budi", found.getClientName());
        assertNull(found.getProjectId());
        assertNull(found.getProjectName());
        assertEquals("catatan", found.getNotes());
        assertNotNull(found.getIssueDate());
        assertNotNull(found.getDueDate());
        assertNotNull(found.getCreatedAt());
        assertAmount("100", found.getTotal());
    }

    @Test
    void insertWithProject() {
        Invoice saved = save("INV-2", projectId, "DRAFT", LocalDate.now().plusDays(7), "100", "0");
        Invoice found = repo.findById(saved.getId()).orElseThrow();
        assertEquals(projectId, found.getProjectId());
        assertEquals("Logo", found.getProjectName());
    }

    @Test
    void updateChangesRow() {
        Invoice saved = save("INV-3", projectId, "DRAFT", LocalDate.now().plusDays(7), "100", "0");
        saved.setTotal(new BigDecimal("250"));
        saved.setStatus("TERKIRIM");
        repo.save(saved);
        Invoice found = repo.findById(saved.getId()).orElseThrow();
        assertAmount("250", found.getTotal());
        assertEquals("TERKIRIM", found.getStatus());
        assertEquals(1, repo.count());
    }

    @Test
    void findByIdMissingIsEmpty() {
        assertTrue(repo.findById(999).isEmpty());
    }

    @Test
    void findAllFilters() {
        seedFour();
        assertEquals(4, repo.findAll(null, null).size());
        assertEquals(4, repo.findAll("  ", "  ").size());
        assertEquals(4, repo.findAll(null, "SEMUA").size());
        assertEquals(1, repo.findAll("inv-b", null).size());
        assertEquals(4, repo.findAll("budi", null).size());
        assertEquals(1, repo.findAll(null, "LUNAS").size());
        assertEquals(2, repo.findAll(null, "JATUH_TEMPO").size());
        assertEquals(1, repo.findAll("inv-d", "SEBAGIAN").size());
        assertTrue(repo.findAll("inv-a", "LUNAS").isEmpty());
    }

    @Test
    void countsAndSums() {
        seedFour();
        assertEquals(4, repo.count());
        assertEquals(1, repo.countByStatus("LUNAS"));
        assertEquals(2, repo.countOverdue());
        assertAmount("600", repo.sumTotal());
        assertAmount("300", repo.sumPaid());
        assertAmount("300", repo.sumOutstanding());
        assertAmount("300", repo.sumOverdueAmount());
    }

    @Test
    void emptyTableAggregatesAreZero() {
        assertEquals(0, repo.count());
        assertEquals(0, repo.countByStatus("LUNAS"));
        assertEquals(0, repo.countOverdue());
        assertAmount("0", repo.sumTotal());
        assertAmount("0", repo.sumPaid());
        assertAmount("0", repo.sumOutstanding());
        assertAmount("0", repo.sumOverdueAmount());
    }

    @Test
    void nextInvoiceNumberUsesYearAndSequence() {
        assertEquals(String.format("INV-%d-0001", LocalDate.now().getYear()), repo.nextInvoiceNumber());
        seedFour();
        assertEquals(String.format("INV-%d-0005", LocalDate.now().getYear()), repo.nextInvoiceNumber());
    }

    @Test
    void findOverdueIsSortedByDueDate() {
        seedFour();
        List<Invoice> overdue = repo.findOverdue();
        assertEquals(2, overdue.size());
        assertEquals("INV-B", overdue.get(0).getInvoiceNumber());
        assertEquals("INV-D", overdue.get(1).getInvoiceNumber());
    }

    @Test
    void itemsAreReplacedAndCascadeOnDelete() {
        Invoice saved = save("INV-4", null, "DRAFT", LocalDate.now().plusDays(7), "100", "0");
        InvoiceItem a = item("Desain", "2", "50");
        InvoiceItem b = item("Revisi", "1", "10");
        repo.replaceItems(saved.getId(), List.of(a, b));
        List<InvoiceItem> items = repo.findItems(saved.getId());
        assertEquals(2, items.size());
        assertEquals("Desain", items.get(0).getDescription());
        assertAmount("2", items.get(0).getQuantity());
        assertAmount("50", items.get(0).getUnitPrice());
        assertAmount("100", items.get(0).getLineTotal());
        assertEquals(saved.getId(), items.get(0).getInvoiceId());

        repo.replaceItems(saved.getId(), List.of(a));
        assertEquals(1, repo.findItems(saved.getId()).size());

        repo.delete(saved.getId());
        assertTrue(repo.findById(saved.getId()).isEmpty());
        assertTrue(repo.findItems(saved.getId()).isEmpty());
    }

    @Test
    void updatePaymentStatusPersists() {
        Invoice saved = save("INV-5", null, "TERKIRIM", LocalDate.now().plusDays(7), "100", "0");
        repo.updatePaymentStatus(saved.getId(), new BigDecimal("40"), "SEBAGIAN");
        Invoice found = repo.findById(saved.getId()).orElseThrow();
        assertAmount("40", found.getAmountPaid());
        assertEquals("SEBAGIAN", found.getStatus());
    }

    private static InvoiceItem item(String desc, String qty, String price) {
        InvoiceItem it = new InvoiceItem();
        it.setDescription(desc);
        it.setQuantity(new BigDecimal(qty));
        it.setUnitPrice(new BigDecimal(price));
        it.setLineTotal(new BigDecimal(qty).multiply(new BigDecimal(price)));
        return it;
    }
}
