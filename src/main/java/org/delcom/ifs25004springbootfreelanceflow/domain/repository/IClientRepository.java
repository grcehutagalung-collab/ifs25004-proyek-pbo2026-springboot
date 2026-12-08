package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Client;
import java.util.List;

public interface IClientRepository extends IRepository<Client, Integer> {
    default List<Client> findByUserId(Integer userId) {
        return findAll().stream().filter(c -> c.userId().equals(userId)).toList();
    }
}
