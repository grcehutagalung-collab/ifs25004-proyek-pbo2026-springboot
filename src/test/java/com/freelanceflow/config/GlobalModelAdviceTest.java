package com.freelanceflow.config;

import com.freelanceflow.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalModelAdviceTest {
    private final GlobalModelAdvice advice = new GlobalModelAdvice();

    @Test
    void currentUserNameHandlesAllCases() {
        assertNull(advice.currentUserName(null));
        assertNull(advice.currentUserName(new MockHttpSession()));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_NAME, "Grace");
        assertEquals("Grace", advice.currentUserName(session));
    }

    @Test
    void isLoggedInHandlesAllCases() {
        assertFalse(advice.isLoggedIn(null));
        assertFalse(advice.isLoggedIn(new MockHttpSession()));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER, "admin");
        assertTrue(advice.isLoggedIn(session));
    }
}
