package com.freelanceflow.config;

import com.freelanceflow.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {
    @ModelAttribute("currentUserName")
    public String currentUserName(HttpSession session) {
        if (session == null) return null;
        Object v = session.getAttribute(AuthService.SESSION_NAME);
        return v == null ? null : v.toString();
    }

    @ModelAttribute("isLoggedIn")
    public boolean isLoggedIn(HttpSession session) {
        return session != null && session.getAttribute(AuthService.SESSION_USER) != null;
    }
}
