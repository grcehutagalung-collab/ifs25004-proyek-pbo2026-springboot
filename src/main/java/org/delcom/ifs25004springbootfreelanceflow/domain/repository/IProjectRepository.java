package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Project;
import java.util.List;

public interface IProjectRepository extends IRepository<Project, Integer> {
    default List<Project> findByClientId(Integer clientId) {
        return findAll().stream().filter(p -> p.clientId().equals(clientId)).toList();
    }
}
