package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Invoice;
import java.util.List;

public interface IInvoiceRepository extends IRepository<Invoice, Integer> {
    default List<Invoice> findByProjectId(Integer projectId) {
        return findAll().stream().filter(i -> i.projectId().equals(projectId)).toList();
    }
}
