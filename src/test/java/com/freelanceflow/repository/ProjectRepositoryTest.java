package com.freelanceflow.repository;

import com.freelanceflow.model.Client;
import com.freelanceflow.model.Project;
import com.freelanceflow.testsupport.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectRepositoryTest {
    private ProjectRepository repo;
    private int clientId;

    @BeforeEach
    void setUp() {
        JdbcTemplate jdbc = TestDb.newJdbc();
        ClientRepository clients = new ClientRepository(jdbc);
        Client c = new Client();
        c.setName("Budi");
        clientId = clients.save(c).getId();
        repo = new ProjectRepository(jdbc);
    }

    private Project save(String name, String status, BigDecimal fee) {
        Project p = new Project();
        p.setClientId(clientId);
        p.setName(name);
        p.setBrief("brief " + name);
        p.setStatus(status);
        p.setFeeTotal(fee);
        return repo.save(p);
    }

    @Test
    void insertDefaultsStatusToAktif() {
        Project saved = save("Logo", null, new BigDecimal("500000"));
        Project found = repo.findById(saved.getId()).orElseThrow();
        assertEquals("AKTIF", found.getStatus());
        assertEquals("Budi", found.getClientName());
        assertEquals(0, new BigDecimal("500000").compareTo(found.getFeeTotal()));
        assertNull(found.getStartDate());
        assertNull(found.getDueDate());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void insertKeepsGivenStatusAndDates() {
        Project p = new Project();
        p.setClientId(clientId);
        p.setName("Web");
        p.setStatus("SELESAI");
        p.setFeeTotal(BigDecimal.TEN);
        p.setStartDate(LocalDate.of(2026, 1, 1));
        p.setDueDate(LocalDate.of(2026, 2, 1));
        Project found = repo.findById(repo.save(p).getId()).orElseThrow();
        assertEquals("SELESAI", found.getStatus());
        assertEquals(LocalDate.of(2026, 1, 1), found.getStartDate());
        assertEquals(LocalDate.of(2026, 2, 1), found.getDueDate());
    }

    @Test
    void missingFeeIsStoredAsZero() {
        Project saved = save("Gratis", "AKTIF", null);
        Project found = repo.findById(saved.getId()).orElseThrow();
        assertEquals(0, BigDecimal.ZERO.compareTo(found.getFeeTotal()));
    }

    @Test
    void updateChangesRow() {
        Project saved = save("Logo", "AKTIF", BigDecimal.ONE);
        saved.setName("Logo v2");
        saved.setStatus("SELESAI");
        repo.save(saved);
        Project found = repo.findById(saved.getId()).orElseThrow();
        assertEquals("Logo v2", found.getName());
        assertEquals("SELESAI", found.getStatus());
        assertEquals(1, repo.count());
    }

    @Test
    void findAllSupportsKeywordAndStatusFilters() {
        save("Logo", "AKTIF", BigDecimal.ONE);
        save("Website", "SELESAI", BigDecimal.ONE);
        assertEquals(2, repo.findAll(null, null).size());
        assertEquals(2, repo.findAll("  ", "  ").size());
        assertEquals(2, repo.findAll(null, "SEMUA").size());
        assertEquals(1, repo.findAll("LOGO", null).size());
        assertEquals(2, repo.findAll("budi", null).size());
        assertEquals(1, repo.findAll(null, "SELESAI").size());
        assertEquals(1, repo.findAll("web", "SELESAI").size());
        assertTrue(repo.findAll("web", "AKTIF").isEmpty());
    }

    @Test
    void findByClientAndCounts() {
        save("Logo", "AKTIF", BigDecimal.ONE);
        save("Website", "SELESAI", BigDecimal.ONE);
        assertEquals(2, repo.findByClient(clientId).size());
        assertTrue(repo.findByClient(clientId + 100).isEmpty());
        assertEquals(2, repo.count());
        assertEquals(1, repo.countActive());
    }

    @Test
    void findByIdMissingAndDelete() {
        assertTrue(repo.findById(999).isEmpty());
        Project saved = save("Logo", "AKTIF", BigDecimal.ONE);
        repo.delete(saved.getId());
        assertEquals(0, repo.count());
    }
}
