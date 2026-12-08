package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Expense(Integer id, Integer projectId, String category, BigDecimal amount, LocalDate expenseDate, String note)
        implements Identifiable<Expense> {
    @Override public Expense withId(Integer newId) { return new Expense(newId, projectId, category, amount, expenseDate, note); }
}
