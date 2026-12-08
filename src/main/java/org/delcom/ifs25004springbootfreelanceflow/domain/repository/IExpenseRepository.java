package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Expense;
import java.util.List;

public interface IExpenseRepository extends IRepository<Expense, Integer> {
    default List<Expense> findByProjectId(Integer projectId) {
        return findAll().stream().filter(e -> e.projectId().equals(projectId)).toList();
    }
}
