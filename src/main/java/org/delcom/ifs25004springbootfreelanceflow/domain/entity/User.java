package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

public record User(Integer id, String username, String passwordHash, String fullName, Role role, String photoPath)
        implements Identifiable<User> {
    @Override public User withId(Integer newId) { return new User(newId, username, passwordHash, fullName, role, photoPath); }
}
