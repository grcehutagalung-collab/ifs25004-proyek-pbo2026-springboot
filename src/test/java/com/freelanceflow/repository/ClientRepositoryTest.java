package com.freelanceflow.repository;

import com.freelanceflow.model.Client;
import com.freelanceflow.testsupport.TestDb;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientRepositoryTest {
    private ClientRepository repo;

    @BeforeEach
    void setUp() {
        repo = new ClientRepository(TestDb.newJdbc());
    }

    private Client save(String name, String company, String email) {
        Client c = new Client();
        c.setName(name);
        c.setCompany(company);
        c.setEmail(email);
        c.setPhone("0812");
        c.setAddress("Jl. Mawar");
        c.setNotes("catatan");
        return repo.save(c);
    }

    @Test
    void saveInsertsAndAssignsId() {
        Client saved = save("Budi", "Acme", "budi@acme.com");
        assertNotNull(saved.getId());
        Client found = repo.findById(saved.getId()).orElseThrow();
        assertEquals("Budi", found.getName());
        assertEquals("Acme", found.getCompany());
        assertEquals("budi@acme.com", found.getEmail());
        assertEquals("0812", found.getPhone());
        assertEquals("Jl. Mawar", found.getAddress());
        assertEquals("catatan", found.getNotes());
        assertNotNull(found.getCreatedAt());
    }

    @Test
    void saveUpdatesExistingRow() {
        Client saved = save("Budi", "Acme", "budi@acme.com");
        saved.setName("Budi Santoso");
        repo.save(saved);
        assertEquals("Budi Santoso", repo.findById(saved.getId()).orElseThrow().getName());
        assertEquals(1, repo.count());
    }

    @Test
    void findAllWithoutKeywordReturnsEverything() {
        save("Budi", "Acme", "budi@acme.com");
        save("Sari", null, "sari@mail.com");
        assertEquals(2, repo.findAll(null).size());
        assertEquals(2, repo.findAll("   ").size());
    }

    @Test
    void findAllFiltersByNameCompanyAndEmail() {
        save("Budi", "Acme", "budi@acme.com");
        save("Sari", null, "sari@mail.com");
        assertEquals(1, repo.findAll("BUDI").size());
        assertEquals(1, repo.findAll("acme").size());
        assertEquals("Sari", repo.findAll("mail.com").get(0).getName());
        assertTrue(repo.findAll("tidak-ada").isEmpty());
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        assertTrue(repo.findById(999).isEmpty());
    }

    @Test
    void deleteRemovesRow() {
        Client saved = save("Budi", "Acme", "budi@acme.com");
        repo.delete(saved.getId());
        assertEquals(0, repo.count());
    }
}
