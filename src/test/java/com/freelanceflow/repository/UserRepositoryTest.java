package com.freelanceflow.repository;

import com.freelanceflow.model.User;
import com.freelanceflow.testsupport.TestDb;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserRepositoryTest {

    @Test
    void findsSeededAdmin() {
        UserRepository repo = new UserRepository(TestDb.newJdbc());
        User u = repo.findByUsername("admin").orElseThrow();
        assertEquals("Administrator", u.getFullName());
        assertEquals("ADMIN", u.getRole());
        assertFalse(u.getPasswordHash().isBlank());
        assertNotNull(u.getId());
        assertNotNull(u.getCreatedAt());
    }

    @Test
    void unknownUserIsEmpty() {
        UserRepository repo = new UserRepository(TestDb.newJdbc());
        assertTrue(repo.findByUsername("nobody").isEmpty());
    }
}
