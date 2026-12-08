package org.delcom.ifs25004springbootfreelanceflow.adapter.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.*;

public final class InMemoryRepositories {
    private InMemoryRepositories() {}

    public static class Users extends InMemoryRepository<User> implements IUserRepository {}
    public static class Clients extends InMemoryRepository<Client> implements IClientRepository {}
    public static class Projects extends InMemoryRepository<Project> implements IProjectRepository {}
    public static class Milestones extends InMemoryRepository<Milestone> implements IMilestoneRepository {}
    public static class Invoices extends InMemoryRepository<Invoice> implements IInvoiceRepository {}
    public static class Payments extends InMemoryRepository<Payment> implements IPaymentRepository {}
    public static class Expenses extends InMemoryRepository<Expense> implements IExpenseRepository {}
}
