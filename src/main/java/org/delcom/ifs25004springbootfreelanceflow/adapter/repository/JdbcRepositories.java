package org.delcom.ifs25004springbootfreelanceflow.adapter.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcRepositories {
    private JdbcRepositories() {}

    public static class Users extends AbstractJdbcRepository<User> implements IUserRepository {
        public Users(JdbcTemplate j) {
            super(j, "users", new String[]{"username", "password_hash", "full_name", "role", "photo_path"},
                    (rs, i) -> new User(rs.getInt("id"), rs.getString("username"), rs.getString("password_hash"),
                            rs.getString("full_name"), Role.valueOf(rs.getString("role")), rs.getString("photo_path")));
        }
        @Override protected Object[] values(User u) {
            return new Object[]{u.username(), u.passwordHash(), u.fullName(), u.role().name(), u.photoPath()};
        }
    }

    public static class Clients extends AbstractJdbcRepository<Client> implements IClientRepository {
        public Clients(JdbcTemplate j) {
            super(j, "clients", new String[]{"user_id", "name", "contact", "organization"},
                    (rs, i) -> new Client(rs.getInt("id"), rs.getInt("user_id"), rs.getString("name"),
                            rs.getString("contact"), rs.getString("organization")));
        }
        @Override protected Object[] values(Client c) {
            return new Object[]{c.userId(), c.name(), c.contact(), c.organization()};
        }
    }

    public static class Projects extends AbstractJdbcRepository<Project> implements IProjectRepository {
        public Projects(JdbcTemplate j) {
            super(j, "projects", new String[]{"client_id", "title", "description", "contract_value", "deadline"},
                    (rs, i) -> new Project(rs.getInt("id"), rs.getInt("client_id"), rs.getString("title"),
                            rs.getString("description"), rs.getBigDecimal("contract_value"), rs.getObject("deadline", LocalDate.class)));
        }
        @Override protected Object[] values(Project p) {
            return new Object[]{p.clientId(), p.title(), p.description(), p.contractValue(), p.deadline()};
        }
    }

    public static class Milestones extends AbstractJdbcRepository<Milestone> implements IMilestoneRepository {
        public Milestones(JdbcTemplate j) {
            super(j, "milestones", new String[]{"project_id", "title", "steps", "amount", "deadline", "done", "estimated_hours"},
                    (rs, i) -> new Milestone(rs.getInt("id"), rs.getInt("project_id"), rs.getString("title"), rs.getString("steps"),
                            rs.getBigDecimal("amount"), rs.getObject("deadline", LocalDate.class), rs.getBoolean("done"),
                            rs.getInt("estimated_hours")));
        }
        @Override protected Object[] values(Milestone m) {
            return new Object[]{m.projectId(), m.title(), m.steps(), m.amount(), m.deadline(), m.done(), m.estimatedHours()};
        }
    }

    public static class Invoices extends AbstractJdbcRepository<Invoice> implements IInvoiceRepository {
        public Invoices(JdbcTemplate j) {
            super(j, "invoices", new String[]{"project_id", "milestone_id", "invoice_number", "amount", "issue_date", "due_date", "status"},
                    (rs, i) -> new Invoice(rs.getInt("id"), rs.getInt("project_id"), rs.getObject("milestone_id", Integer.class),
                            rs.getString("invoice_number"), rs.getBigDecimal("amount"), rs.getObject("issue_date", LocalDate.class),
                            rs.getObject("due_date", LocalDate.class), InvoiceStatus.valueOf(rs.getString("status"))));
        }
        @Override protected Object[] values(Invoice v) {
            return new Object[]{v.projectId(), v.milestoneId(), v.number(), v.amount(), v.issueDate(), v.dueDate(), v.status().name()};
        }
    }

    public static class Payments extends AbstractJdbcRepository<Payment> implements IPaymentRepository {
        public Payments(JdbcTemplate j) {
            super(j, "payments", new String[]{"invoice_id", "amount", "paid_date", "note", "proof_path"},
                    (rs, i) -> new Payment(rs.getInt("id"), rs.getInt("invoice_id"), rs.getBigDecimal("amount"),
                            rs.getObject("paid_date", LocalDate.class), rs.getString("note"), rs.getString("proof_path")));
        }
        @Override protected Object[] values(Payment p) {
            return new Object[]{p.invoiceId(), p.amount(), p.paidDate(), p.note(), p.proofPath()};
        }
    }

    public static class Expenses extends AbstractJdbcRepository<Expense> implements IExpenseRepository {
        public Expenses(JdbcTemplate j) {
            super(j, "expenses", new String[]{"project_id", "category", "amount", "expense_date", "note"},
                    (rs, i) -> new Expense(rs.getInt("id"), rs.getInt("project_id"), rs.getString("category"),
                            rs.getBigDecimal("amount"), rs.getObject("expense_date", LocalDate.class), rs.getString("note")));
        }
        @Override protected Object[] values(Expense e) {
            return new Object[]{e.projectId(), e.category(), e.amount(), e.expenseDate(), e.note()};
        }
    }
}
