package com.freelanceflow.controller;

import com.freelanceflow.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthControllerTest {
    private AuthService authService;
    private AuthController controller;
    private final MockHttpSession session = new MockHttpSession();

    @BeforeEach
    void setUp() {
        authService = Mockito.mock(AuthService.class);
        controller = new AuthController(authService);
    }

    @Test
    void loginPageRedirectsWhenAlreadyLoggedIn() {
        when(authService.isLoggedIn(session)).thenReturn(true);
        assertEquals("redirect:/", controller.loginPage(session, new ExtendedModelMap()));
    }

    @Test
    void loginPageShowsFormOtherwise() {
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("login", controller.loginPage(session, model));
        assertEquals("Masuk", model.getAttribute("pageTitle"));
    }

    @Test
    void doLoginRedirectsOnSuccess() {
        when(authService.login("admin", "pw", session)).thenReturn(true);
        assertEquals("redirect:/", controller.doLogin("admin", "pw", session, new ExtendedModelMap()));
    }

    @Test
    void doLoginShowsErrorOnFailure() {
        when(authService.login("admin", "bad", session)).thenReturn(false);
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("login", controller.doLogin("admin", "bad", session, model));
        assertEquals("Username atau password salah.", model.getAttribute("error"));
        assertEquals("admin", model.getAttribute("username"));
    }

    @Test
    void logoutInvalidatesAndRedirects() {
        assertEquals("redirect:/login", controller.logout(session));
        verify(authService).logout(session);
    }
}
