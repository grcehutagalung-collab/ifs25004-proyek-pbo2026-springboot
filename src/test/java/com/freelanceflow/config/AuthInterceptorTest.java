package com.freelanceflow.config;

import com.freelanceflow.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthInterceptorTest {
    private final AuthInterceptor interceptor = new AuthInterceptor();

    private boolean call(MockHttpServletRequest request, MockHttpServletResponse response) throws Exception {
        return interceptor.preHandle(request, response, new Object());
    }

    @Test
    void publicPathsAreAlwaysAllowed() throws Exception {
        for (String path : new String[]{"/login", "/css/app.css", "/js/app.js", "/images/a.png",
                "/webjars/x.js", "/error", "/about", "/robots.txt"}) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            assertTrue(call(new MockHttpServletRequest("GET", path), response), path);
            assertEquals(200, response.getStatus());
        }
    }

    @Test
    void redirectsToLoginWithoutSession() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertFalse(call(new MockHttpServletRequest("GET", "/clients"), response));
        assertEquals("/login", response.getRedirectedUrl());
    }

    @Test
    void redirectsToLoginWhenSessionHasNoUser() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/clients");
        request.setSession(new MockHttpSession());
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertFalse(call(request, response));
        assertEquals("/login", response.getRedirectedUrl());
    }

    @Test
    void allowsLoggedInUser() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.SESSION_USER, "admin");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/clients");
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertTrue(call(request, response));
        assertEquals(null, response.getRedirectedUrl());
    }
}
