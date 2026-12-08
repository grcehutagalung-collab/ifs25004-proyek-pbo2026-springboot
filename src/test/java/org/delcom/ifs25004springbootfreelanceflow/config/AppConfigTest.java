package org.delcom.ifs25004springbootfreelanceflow.config;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.util.UUID;
import org.delcom.ifs25004springbootfreelanceflow.adapter.ai.InMemoryFreelanceAiService;
import org.delcom.ifs25004springbootfreelanceflow.adapter.ai.OpenAiFreelanceAiService;
import org.delcom.ifs25004springbootfreelanceflow.adapter.repository.SchemaInitializer;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.*;
import org.delcom.ifs25004springbootfreelanceflow.usecase.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class AppConfigTest {
    @Test void composesAllLayersAndSeedsAdmin() throws Exception {
        JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", ""));
        AppConfig c = new AppConfig();
        Clock clock = c.clock();
        IPasswordHasher hasher = c.passwordHasher();
        SchemaInitializer schema = c.schemaInitializer(jdbc);
        IUserRepository users = c.userRepository(jdbc, schema);
        IClientRepository clients = c.clientRepository(jdbc, schema);
        IProjectRepository projects = c.projectRepository(jdbc, schema);
        IMilestoneRepository milestones = c.milestoneRepository(jdbc, schema);
        IInvoiceRepository invoices = c.invoiceRepository(jdbc, schema);
        IPaymentRepository payments = c.paymentRepository(jdbc, schema);
        IExpenseRepository expenses = c.expenseRepository(jdbc, schema);
        IFreelanceAiService ai = c.aiService("", "", "m");

        AuthUseCase auth = c.authUseCase(users, hasher);
        InvoiceUseCase invoiceUseCase = c.invoiceUseCase(invoices, payments, clock);
        assertNotNull(c.clientUseCase(clients));
        assertNotNull(c.projectUseCase(projects, milestones));
        assertNotNull(c.paymentUseCase(payments, invoiceUseCase, clock));
        assertNotNull(c.expenseUseCase(expenses, clock));
        assertNotNull(c.aiUseCase(ai));
        assertNotNull(c.radarUseCase(clients, projects, invoices, payments, expenses, invoiceUseCase, clock));

        c.seedRoot(auth, "admin", "Admin", "rootpass1").run(null);
        assertEquals(1, auth.listUsers().size());
        c.seedRoot(auth, "lain", "Lain", "").run(null);
        assertEquals(1, auth.listUsers().size());
    }

    @Test void picksAiImplementationFromConfig() {
        AppConfig c = new AppConfig();
        assertInstanceOf(InMemoryFreelanceAiService.class, c.aiService("", "k", "m"));
        assertInstanceOf(InMemoryFreelanceAiService.class, c.aiService("http://x", "", "m"));
        assertInstanceOf(OpenAiFreelanceAiService.class, c.aiService("http://x", "k", "m"));
    }
}
