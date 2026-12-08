package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

public interface IPasswordHasher {
    String hash(String raw);
    boolean matches(String raw, String hash);
}
