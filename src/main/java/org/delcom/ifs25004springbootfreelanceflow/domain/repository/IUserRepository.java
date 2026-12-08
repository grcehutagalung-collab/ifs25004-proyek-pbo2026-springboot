package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.User;
import java.util.Optional;

public interface IUserRepository extends IRepository<User, Integer> {
    default Optional<User> findByUsername(String username) {
        return findAll().stream().filter(u -> u.username().equalsIgnoreCase(username)).findFirst();
    }
}
