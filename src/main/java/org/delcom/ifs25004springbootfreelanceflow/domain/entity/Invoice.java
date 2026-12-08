package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Invoice(Integer id, Integer projectId, Integer milestoneId, String number, BigDecimal amount,
                      LocalDate issueDate, LocalDate dueDate, InvoiceStatus status) implements Identifiable<Invoice> {
    @Override public Invoice withId(Integer newId) {
        return new Invoice(newId, projectId, milestoneId, number, amount, issueDate, dueDate, status);
    }
}
