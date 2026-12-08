package org.delcom.ifs25004springbootfreelanceflow.usecase;

import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.adapter.repository.InMemoryRepositories;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Role;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.User;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IPasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthUseCaseTest {
    static class FakeHasher implements IPasswordHasher {
        @Override public String hash(String raw) { return "H(" + raw + ")"; }
        @Override public boolean matches(String raw, String hash) { return hash(raw).equals(hash); }
    }

    private AuthUseCase auth;

    @BeforeEach void setUp() { auth = new AuthUseCase(new InMemoryRepositories.Users(), new FakeHasher()); }

    @Test void registerCreatesUserWithHashedPassword() {
        User u = auth.register(" budi ", "Budi", "password1");
        assertEquals("budi", u.username());
        assertEquals(Role.USER, u.role());
        assertEquals("H(password1)", u.passwordHash());
        assertEquals(1, auth.listUsers().size());
    }

    @Test void registerRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> auth.register("", "Budi", "password1"));
        assertThrows(ValidationException.class, () -> auth.register("budi", " ", "password1"));
        assertThrows(ValidationException.class, () -> auth.register("budi", "Budi", null));
        assertThrows(ValidationException.class, () -> auth.register("budi", "Budi", "pendek"));
        auth.register("budi", "Budi", "password1");
        assertThrows(ValidationException.class, () -> auth.register("BUDI", "Lain", "password1"));
    }

    @Test void seedRootCreatesAdminOnlyOnce() {
        auth.seedRoot("admin", "Admin", "rootpass1");
        auth.seedRoot("admin", "Admin", "rootpass1");
        assertEquals(1, auth.listUsers().size());
        assertEquals(Role.ADMIN, auth.listUsers().get(0).role());
    }

    @Test void loginChecksCredentials() {
        auth.register("budi", "Budi", "password1");
        assertEquals("budi", auth.login(" budi ", "password1").username());
        assertThrows(ValidationException.class, () -> auth.login("budi", "salahsalah"));
        assertThrows(ValidationException.class, () -> auth.login("tidakada", "password1"));
        assertThrows(ValidationException.class, () -> auth.login(" ", "password1"));
        assertThrows(ValidationException.class, () -> auth.login("budi", ""));
    }

    @Test void updateProfile() {
        User u = auth.register("budi", "Budi", "password1");
        User a = auth.updateProfile(u.id(), "Budi Baru", null, null);
        assertEquals("Budi Baru", a.fullName());
        assertEquals("H(password1)", a.passwordHash());
        assertNull(a.photoPath());
        User b = auth.updateProfile(u.id(), "Budi Baru", "   ", "/uploads/f.png");
        assertEquals("H(password1)", b.passwordHash());
        assertEquals("/uploads/f.png", b.photoPath());
        User c = auth.updateProfile(u.id(), "Budi Baru", "passwordbaru", null);
        assertEquals("H(passwordbaru)", c.passwordHash());
        assertEquals("/uploads/f.png", c.photoPath());
        assertThrows(ValidationException.class, () -> auth.updateProfile(u.id(), "Budi", "pendek", null));
        assertThrows(ValidationException.class, () -> auth.updateProfile(u.id(), " ", null, null));
        assertThrows(EntityNotFoundException.class, () -> auth.updateProfile(99, "X", null, null));
    }
}
