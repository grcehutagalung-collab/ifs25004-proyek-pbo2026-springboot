package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Expense;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IExpenseRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class ExpenseUseCase {
    private final IExpenseRepository expenses;
    private final Clock clock;

    public ExpenseUseCase(IExpenseRepository expenses, Clock clock) {
        this.expenses = expenses;
        this.clock = clock;
    }

    public Expense add(Integer projectId, String category, BigDecimal amount, LocalDate date, String note) {
        return expenses.save(new Expense(null, Validator.required(projectId, "Proyek"), Validator.notBlank(category, "Kategori"),
                Validator.positive(amount, "Jumlah pengeluaran"), date == null ? LocalDate.now(clock) : date, note));
    }

    public void delete(Integer id) {
        expenses.findById(id).orElseThrow(() -> new EntityNotFoundException("Pengeluaran", id));
        expenses.deleteById(id);
    }

    public List<Expense> listByProject(Integer projectId) { return expenses.findByProjectId(projectId); }
}
