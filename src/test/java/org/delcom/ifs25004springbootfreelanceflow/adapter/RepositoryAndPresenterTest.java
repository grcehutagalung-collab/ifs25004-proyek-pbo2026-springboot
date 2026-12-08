package org.delcom.ifs25004springbootfreelanceflow.adapter;

import static org.delcom.ifs25004springbootfreelanceflow.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.adapter.presenter.Presenter;
import org.delcom.ifs25004springbootfreelanceflow.adapter.repository.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Menguji repository JDBC di H2 (mode PostgreSQL). */
class RepositoryAndPresenterTest {
    private JdbcTemplate jdbc;
    private JdbcRepositories.Users users;
    private JdbcRepositories.Clients clients;
    private JdbcRepositories.Projects projects;
    private JdbcRepositories.Milestones milestones;
    private JdbcRepositories.Invoices invoices;
    private JdbcRepositories.Payments payments;
    private JdbcRepositories.Expenses expenses;

    @BeforeEach void setUp() {
        jdbc = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", ""));
        SchemaInitializer init = new SchemaInitializer(jdbc);
        init.init();
        init.init(); // idempoten
        users = new JdbcRepositories.Users(jdbc);
        clients = new JdbcRepositories.Clients(jdbc);
        projects = new JdbcRepositories.Projects(jdbc);
        milestones = new JdbcRepositories.Milestones(jdbc);
        invoices = new JdbcRepositories.Invoices(jdbc);
        payments = new JdbcRepositories.Payments(jdbc);
        expenses = new JdbcRepositories.Expenses(jdbc);
    }

    @Test void fullChainInsertFindUpdateDelete() {
        User u = users.save(new User(null, "budi", "hash", "Budi", Role.USER, null));
        assertNotNull(u.id());
        assertEquals("Budi", users.findByUsername("BUDI").orElseThrow().fullName());
        assertTrue(users.findByUsername("none").isEmpty());
        users.save(new User(u.id(), "budi", "hash2", "Budi B", Role.ADMIN, "/uploads/a.png"));
        User reloaded = users.findById(u.id()).orElseThrow();
        assertEquals(Role.ADMIN, reloaded.role());
        assertEquals("/uploads/a.png", reloaded.photoPath());

        Client c = clients.save(new Client(null, u.id(), "PT Maju", "0812", "Maju"));
        assertEquals(1, clients.findByUserId(u.id()).size());
        Project p = projects.save(new Project(null, c.id(), "Web", "desc", bd("5000000"), TODAY.plusDays(30)));
        assertEquals(1, projects.findByClientId(c.id()).size());
        projects.save(new Project(p.id(), c.id(), "Web v2", null, bd("6000000"), null));
        assertEquals("Web v2", projects.findById(p.id()).orElseThrow().title());
        assertNull(projects.findById(p.id()).orElseThrow().deadline());

        Milestone m = milestones.save(new Milestone(null, p.id(), "Desain", "s", bd("100"), null, false, 4));
        milestones.save(new Milestone(m.id(), p.id(), "Desain", "s", bd("100"), TODAY, true, 4));
        assertTrue(milestones.findByProjectId(p.id()).get(0).done());

        Invoice i = invoices.save(new Invoice(null, p.id(), m.id(), "INV-1", bd("100"), TODAY, TODAY.plusDays(7), InvoiceStatus.DRAFT));
        Invoice noMilestone = invoices.save(new Invoice(null, p.id(), null, "INV-2", bd("50"), TODAY, TODAY, InvoiceStatus.TERKIRIM));
        assertNull(invoices.findById(noMilestone.id()).orElseThrow().milestoneId());
        assertEquals(m.id(), invoices.findById(i.id()).orElseThrow().milestoneId());
        assertEquals(2, invoices.findByProjectId(p.id()).size());
        assertEquals(noMilestone.id(), invoices.findAll().get(0).id());

        Payment pay = payments.save(new Payment(null, i.id(), bd("40"), TODAY, "DP", "/uploads/b.png"));
        assertEquals(1, payments.findByInvoiceId(i.id()).size());
        assertEquals("/uploads/b.png", payments.findById(pay.id()).orElseThrow().proofPath());
        Expense e = expenses.save(new Expense(null, p.id(), "Hosting", bd("50000"), TODAY, null));
        assertEquals(1, expenses.findByProjectId(p.id()).size());
        assertEquals("Hosting", expenses.findById(e.id()).orElseThrow().category());

        clients.deleteById(c.id()); // cascade ke proyek, milestone, invoice, pembayaran, pengeluaran
        assertTrue(projects.findAll().isEmpty());
        assertTrue(payments.findAll().isEmpty());
        assertTrue(expenses.findAll().isEmpty());
        assertTrue(invoices.findById(i.id()).isEmpty());
    }

    @Test void presenterFormatsMoneyAndLabels() {
        assertEquals("Rp 1.500.000", Presenter.rupiah(bd("1500000")));
        assertEquals("Draft", Presenter.label(InvoiceStatus.DRAFT));
        assertEquals("Terkirim", Presenter.label(InvoiceStatus.TERKIRIM));
        assertEquals("Dibayar sebagian", Presenter.label(InvoiceStatus.DIBAYAR_SEBAGIAN));
        assertEquals("Lunas", Presenter.label(InvoiceStatus.LUNAS));
        assertEquals("Telat", Presenter.label(InvoiceStatus.TELAT));
        assertEquals("Dibatalkan", Presenter.label(InvoiceStatus.BATAL));
    }

    @Test void inMemoryRepositoryBehavesLikeJdbc() {
        InMemoryRepositories.Clients repo = new InMemoryRepositories.Clients();
        Client a = repo.save(new Client(null, 1, "A", null, null));
        Client b = repo.save(new Client(null, 1, "B", null, null));
        repo.save(new Client(a.id(), 1, "A2", null, null));
        assertEquals("B", repo.findAll().get(0).name());
        assertEquals("A2", repo.findById(a.id()).orElseThrow().name());
        repo.deleteById(b.id());
        assertEquals(1, repo.findAll().size());
    }
}
