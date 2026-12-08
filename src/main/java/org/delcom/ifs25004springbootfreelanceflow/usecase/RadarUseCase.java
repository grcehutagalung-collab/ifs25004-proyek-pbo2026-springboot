package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/** "Radar Tagihan": ringkasan piutang, pemasukan/pengeluaran bulan ini, umur piutang, dan risiko klien. */
public class RadarUseCase {
    public static final String AGING_0_7 = "0-7 hari";
    public static final String AGING_8_30 = "8-30 hari";
    public static final String AGING_30_PLUS = ">30 hari";

    private final IClientRepository clients;
    private final IProjectRepository projects;
    private final IInvoiceRepository invoices;
    private final IPaymentRepository payments;
    private final IExpenseRepository expenses;
    private final InvoiceUseCase invoiceUseCase;
    private final Clock clock;

    public RadarUseCase(IClientRepository clients, IProjectRepository projects, IInvoiceRepository invoices,
                        IPaymentRepository payments, IExpenseRepository expenses, InvoiceUseCase invoiceUseCase, Clock clock) {
        this.clients = clients;
        this.projects = projects;
        this.invoices = invoices;
        this.payments = payments;
        this.expenses = expenses;
        this.invoiceUseCase = invoiceUseCase;
        this.clock = clock;
    }

    public RadarSummary summary(Integer userId) {
        LocalDate today = LocalDate.now(clock);
        YearMonth month = YearMonth.from(today);
        List<Client> myClients = clients.findByUserId(userId);
        Set<Integer> clientIds = myClients.stream().map(Client::id).collect(Collectors.toSet());
        Map<Integer, Integer> projectToClient = projects.findAll().stream().filter(p -> clientIds.contains(p.clientId()))
                .collect(Collectors.toMap(Project::id, Project::clientId));
        List<InvoiceView> views = invoices.findAll().stream().filter(i -> projectToClient.containsKey(i.projectId()))
                .map(invoiceUseCase::view).toList();
        Set<Integer> invoiceIds = views.stream().map(v -> v.invoice().id()).collect(Collectors.toSet());

        List<InvoiceView> active = views.stream().filter(v -> v.status() == InvoiceStatus.TERKIRIM
                || v.status() == InvoiceStatus.DIBAYAR_SEBAGIAN || v.status() == InvoiceStatus.TELAT).toList();
        BigDecimal receivable = sum(active.stream().map(InvoiceView::remaining));
        long late = views.stream().filter(v -> v.status() == InvoiceStatus.TELAT).count();
        long dueSoon = active.stream().filter(v -> v.status() != InvoiceStatus.TELAT
                && !v.invoice().dueDate().isAfter(today.plusDays(7))).count();

        BigDecimal income = sum(payments.findAll().stream().filter(p -> invoiceIds.contains(p.invoiceId()))
                .filter(p -> YearMonth.from(p.paidDate()).equals(month)).map(Payment::amount));
        BigDecimal spent = sum(expenses.findAll().stream().filter(e -> projectToClient.containsKey(e.projectId()))
                .filter(e -> YearMonth.from(e.expenseDate()).equals(month)).map(Expense::amount));

        return new RadarSummary(receivable, late, dueSoon, income, spent, aging(views), risks(myClients, views, projectToClient));
    }

    /** Laba proyek = pembayaran masuk dikurangi pengeluaran proyek. */
    public BigDecimal projectProfit(Integer projectId) {
        BigDecimal income = sum(invoices.findByProjectId(projectId).stream().flatMap(i -> payments.findByInvoiceId(i.id()).stream())
                .map(Payment::amount));
        return income.subtract(sum(expenses.findByProjectId(projectId).stream().map(Expense::amount)));
    }

    private Map<String, BigDecimal> aging(List<InvoiceView> views) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        map.put(AGING_0_7, BigDecimal.ZERO);
        map.put(AGING_8_30, BigDecimal.ZERO);
        map.put(AGING_30_PLUS, BigDecimal.ZERO);
        for (InvoiceView v : views) {
            if (v.status() != InvoiceStatus.TELAT) continue;
            String bucket = v.daysLate() <= 7 ? AGING_0_7 : v.daysLate() <= 30 ? AGING_8_30 : AGING_30_PLUS;
            map.merge(bucket, v.remaining(), BigDecimal::add);
        }
        return map;
    }

    private List<ClientRisk> risks(List<Client> myClients, List<InvoiceView> views, Map<Integer, Integer> projectToClient) {
        List<ClientRisk> result = new ArrayList<>();
        for (Client c : myClients) {
            List<InvoiceView> own = views.stream().filter(v -> c.id().equals(projectToClient.get(v.invoice().projectId()))).toList();
            if (own.isEmpty()) continue;
            long bad = own.stream().filter(v -> v.status() == InvoiceStatus.TELAT || v.paidLate()).count();
            result.add(new ClientRisk(c.name(), (int) (bad * 100 / own.size()), own.size()));
        }
        result.sort(Comparator.comparingInt(ClientRisk::percent).reversed());
        return result;
    }

    private static BigDecimal sum(java.util.stream.Stream<BigDecimal> values) {
        return values.reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
