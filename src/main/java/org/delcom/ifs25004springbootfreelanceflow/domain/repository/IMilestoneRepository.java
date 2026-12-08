package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Milestone;
import java.util.List;

public interface IMilestoneRepository extends IRepository<Milestone, Integer> {
    default List<Milestone> findByProjectId(Integer projectId) {
        return findAll().stream().filter(m -> m.projectId().equals(projectId)).toList();
    }
}
