package org.delcom.ifs25004springbootfreelanceflow.framework.auth;

import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IPasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** BCrypt (salted + adaptive). Jangan memakai SHA-256/MD5 untuk password. */
public class PasswordHasher implements IPasswordHasher {
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    @Override public String hash(String raw) { return ENCODER.encode(raw); }

    @Override public boolean matches(String raw, String hash) { return ENCODER.matches(raw, hash); }
}
