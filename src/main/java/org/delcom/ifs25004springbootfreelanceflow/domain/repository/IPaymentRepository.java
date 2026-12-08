package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Payment;
import java.util.List;

public interface IPaymentRepository extends IRepository<Payment, Integer> {
    default List<Payment> findByInvoiceId(Integer invoiceId) {
        return findAll().stream().filter(p -> p.invoiceId().equals(invoiceId)).toList();
    }
}
