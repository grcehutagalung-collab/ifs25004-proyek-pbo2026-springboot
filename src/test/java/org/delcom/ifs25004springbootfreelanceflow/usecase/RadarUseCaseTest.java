package org.delcom.ifs25004springbootfreelanceflow.usecase;

import static org.delcom.ifs25004springbootfreelanceflow.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.adapter.repository.InMemoryRepositories;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RadarUseCaseTest {
    private InMemoryRepositories.Clients clients;
    private InMemoryRepositories.Projects projects;
    private InMemoryRepositories.Invoices invoices;
    private InMemoryRepositories.Payments payments;
    private InMemoryRepositories.Expenses expenses;
    private RadarUseCase radar;
    private Integer projectA;

    private Integer project(Integer clientId) {
        return projects.save(new Project(null, clientId, "P", null, bd("1"), null)).id();
    }

    private Integer invoice(Integer projectId, String amount, LocalDate due, InvoiceStatus st) {
        return invoices.save(new Invoice(null, projectId, null, "N", bd(amount), TODAY.minusDays(90), due, st)).id();
    }

    private void pay(Integer invoiceId, String amount, LocalDate date) {
        payments.save(new Payment(null, invoiceId, bd(amount), date, null, null));
    }

    @BeforeEach void setUp() {
        clients = new InMemoryRepositories.Clients();
        projects = new InMemoryRepositories.Projects();
        invoices = new InMemoryRepositories.Invoices();
        payments = new InMemoryRepositories.Payments();
        expenses = new InMemoryRepositories.Expenses();
        InvoiceUseCase iu = new InvoiceUseCase(invoices, payments, CLOCK);
        radar = new RadarUseCase(clients, projects, invoices, payments, expenses, iu, CLOCK);

        Integer a = clients.save(new Client(null, 1, "Klien A", null, null)).id();
        Integer b = clients.save(new Client(null, 1, "Klien B", null, null)).id();
        clients.save(new Client(null, 1, "Klien Tanpa Invoice", null, null));
        Integer c = clients.save(new Client(null, 2, "Milik User Lain", null, null)).id();

        projectA = project(a);
        invoice(projectA, "1000", TODAY.minusDays(18), InvoiceStatus.TERKIRIM);          // telat 18 hari
        invoice(projectA, "500", TODAY.minusDays(5), InvoiceStatus.TERKIRIM);            // telat 5 hari
        Integer i3 = invoice(projectA, "200", TODAY.minusDays(341), InvoiceStatus.TERKIRIM); // telat >30
        Integer i4 = invoice(projectA, "300", TODAY.plusDays(2), InvoiceStatus.TERKIRIM);    // jatuh tempo minggu ini
        invoice(projectA, "400", TODAY.plusDays(60), InvoiceStatus.TERKIRIM);
        invoice(projectA, "999", TODAY.plusDays(60), InvoiceStatus.DRAFT);
        pay(i3, "50", LocalDate.of(2026, 11, 5));
        pay(i4, "100", TODAY);

        Integer pb = project(b);
        Integer j1 = invoice(pb, "100", TODAY.plusDays(30), InvoiceStatus.TERKIRIM);
        Integer j2 = invoice(pb, "100", TODAY.minusDays(20), InvoiceStatus.TERKIRIM);
        pay(j1, "100", TODAY.minusDays(7));
        pay(j2, "100", TODAY.minusDays(6));

        Integer pc = project(c);
        pay(invoice(pc, "100", TODAY.plusDays(5), InvoiceStatus.TERKIRIM), "70", TODAY);
        expenses.save(new Expense(null, projectA, "Hosting", bd("40"), TODAY, null));
        expenses.save(new Expense(null, projectA, "Domain", bd("10"), LocalDate.of(2026, 11, 1), null));
        expenses.save(new Expense(null, pc, "Lain", bd("999"), TODAY, null));
    }

    @Test void summaryCountsOnlyOwnData() {
        RadarSummary s = radar.summary(1);
        assertMoney("2250", s.totalReceivable());
        assertEquals(3, s.lateCount());
        assertEquals(1, s.dueThisWeekCount());
        assertMoney("300", s.incomeThisMonth());
        assertMoney("40", s.expenseThisMonth());
        assertMoney("500", s.aging().get(RadarUseCase.AGING_0_7));
        assertMoney("1000", s.aging().get(RadarUseCase.AGING_8_30));
        assertMoney("150", s.aging().get(RadarUseCase.AGING_30_PLUS));
    }

    @Test void clientRiskIsSortedAndSkipsClientsWithoutInvoices() {
        var risks = radar.summary(1).riskyClients();
        assertEquals(2, risks.size());
        assertTrue(risks.get(0).percent() >= risks.get(1).percent());
        assertTrue(risks.stream().anyMatch(r -> r.clientName().equals("Klien A") && r.percent() == 50 && r.invoiceCount() == 6));
        assertTrue(risks.stream().anyMatch(r -> r.clientName().equals("Klien B") && r.percent() == 50 && r.invoiceCount() == 2));
    }

    @Test void emptyUserHasZeroSummary() {
        RadarSummary s = radar.summary(77);
        assertMoney("0", s.totalReceivable());
        assertEquals(0, s.lateCount());
        assertTrue(s.riskyClients().isEmpty());
    }

    @Test void projectProfitIsIncomeMinusExpenses() {
        assertMoney("100", radar.projectProfit(projectA));
    }
}
