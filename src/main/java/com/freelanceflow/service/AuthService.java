package com.freelanceflow.service;

import com.freelanceflow.model.User;
import com.freelanceflow.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    public static final String SESSION_USER = "AUTH_USER";
    public static final String SESSION_NAME = "AUTH_NAME";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean login(String username, String password, HttpSession session) {
        return userRepository.findByUsername(username)
                .filter(u -> passwordEncoder.matches(password, u.getPasswordHash()))
                .map(u -> {
                    session.setAttribute(SESSION_USER, u.getUsername());
                    session.setAttribute(SESSION_NAME, u.getFullName());
                    session.setAttribute("AUTH_ROLE", u.getRole());
                    return true;
                }).orElse(false);
    }

    public void logout(HttpSession session) {
        session.invalidate();
    }

    public boolean isLoggedIn(HttpSession session) {
        return session != null && session.getAttribute(SESSION_USER) != null;
    }

    public String currentName(HttpSession session) {
        Object v = session.getAttribute(SESSION_NAME);
        return v == null ? "Admin" : v.toString();
    }
}
