package com.freelanceflow.service;

import com.freelanceflow.model.User;
import com.freelanceflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    private UserRepository userRepository;
    private PasswordEncoder encoder;
    private AuthService service;

    @BeforeEach
    void setUp() {
        userRepository = Mockito.mock(UserRepository.class);
        encoder = Mockito.mock(PasswordEncoder.class);
        service = new AuthService(userRepository, encoder);
    }

    private User user() {
        User u = new User();
        u.setUsername("admin");
        u.setPasswordHash("hash");
        u.setFullName("Administrator");
        u.setRole("ADMIN");
        return u;
    }

    @Test
    void loginSucceedsWithCorrectPassword() {
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user()));
        when(encoder.matches("pw", "hash")).thenReturn(true);
        MockHttpSession session = new MockHttpSession();

        assertTrue(service.login("admin", "pw", session));
        assertEquals("admin", session.getAttribute(AuthService.SESSION_USER));
        assertEquals("Administrator", session.getAttribute(AuthService.SESSION_NAME));
        assertEquals("ADMIN", session.getAttribute("AUTH_ROLE"));
    }

    @Test
    void loginFailsWithWrongPassword() {
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user()));
        when(encoder.matches("bad", "hash")).thenReturn(false);
        MockHttpSession session = new MockHttpSession();

        assertFalse(service.login("admin", "bad", session));
        assertNull(session.getAttribute(AuthService.SESSION_USER));
    }

    @Test
    void loginFailsForUnknownUser() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());
        assertFalse(service.login("ghost", "pw", new MockHttpSession()));
    }

    @Test
    void logoutInvalidatesSession() {
        MockHttpSession session = new MockHttpSession();
        service.logout(session);
        assertTrue(session.isInvalid());
    }

    @Test
    void isLoggedInChecksSession() {
        assertFalse(service.isLoggedIn(null));
        assertFalse(service.isLoggedIn(new MockHttpSession()));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER, "admin");
        assertTrue(service.isLoggedIn(session));
    }

    @Test
    void currentNameFallsBackToAdmin() {
        MockHttpSession session = new MockHttpSession();
        assertEquals("Admin", service.currentName(session));
        session.setAttribute(AuthService.SESSION_NAME, "Grace");
        assertEquals("Grace", service.currentName(session));
    }
}
