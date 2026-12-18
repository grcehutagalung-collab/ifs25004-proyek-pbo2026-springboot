package com.freelanceflow.service;

import com.freelanceflow.model.Client;
import com.freelanceflow.model.Invoice;
import com.freelanceflow.model.InvoiceItem;
import com.freelanceflow.model.Payment;
import com.freelanceflow.model.Project;
import com.freelanceflow.repository.ClientRepository;
import com.freelanceflow.repository.InvoiceRepository;
import com.freelanceflow.repository.PaymentRepository;
import com.freelanceflow.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvoiceServiceTest {
    private InvoiceRepository invoiceRepo;
    private PaymentRepository paymentRepo;
    private ClientRepository clientRepo;
    private ProjectRepository projectRepo;
    private InvoiceService service;

    @BeforeEach
    void setUp() {
        invoiceRepo = Mockito.mock(InvoiceRepository.class);
        paymentRepo = Mockito.mock(PaymentRepository.class);
        clientRepo = Mockito.mock(ClientRepository.class);
        projectRepo = Mockito.mock(ProjectRepository.class);
        service = new InvoiceService(invoiceRepo, paymentRepo, clientRepo, projectRepo);
        when(invoiceRepo.save(any(Invoice.class))).thenAnswer(call -> {
            Invoice inv = call.getArgument(0);
            inv.setId(9);
            return inv;
        });
    }

    private static InvoiceItem item(String desc, String qty, String price) {
        InvoiceItem it = new InvoiceItem();
        it.setDescription(desc);
        it.setQuantity(qty == null ? null : new BigDecimal(qty));
        it.setUnitPrice(price == null ? null : new BigDecimal(price));
        return it;
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "actual=" + actual);
    }

    // ---------- delegasi sederhana ----------

    @Test
    void delegatesReadOperations() {
        List<Invoice> invoices = List.of(new Invoice());
        List<InvoiceItem> items = List.of(new InvoiceItem());
        List<Payment> payments = List.of(new Payment());
        List<Client> clients = List.of(new Client());
        List<Project> projects = List.of(new Project());
        when(invoiceRepo.findAll("q", "LUNAS")).thenReturn(invoices);
        when(invoiceRepo.findItems(1)).thenReturn(items);
        when(paymentRepo.findByInvoice(1)).thenReturn(payments);
        when(clientRepo.findAll(null)).thenReturn(clients);
        when(projectRepo.findAll(null, null)).thenReturn(projects);
        when(invoiceRepo.nextInvoiceNumber()).thenReturn("INV-2026-0001");
        when(invoiceRepo.findOverdue()).thenReturn(invoices);

        assertSame(invoices, service.list("q", "LUNAS"));
        assertSame(items, service.items(1));
        assertSame(payments, service.payments(1));
        assertSame(clients, service.clients());
        assertSame(projects, service.projects());
        assertEquals("INV-2026-0001", service.nextNumber());
        assertSame(invoices, service.overdue());
    }

    @Test
    void getReturnsInvoiceOrThrows() {
        Invoice inv = new Invoice();
        when(invoiceRepo.findById(1)).thenReturn(Optional.of(inv));
        when(invoiceRepo.findById(2)).thenReturn(Optional.empty());

        assertSame(inv, service.get(1));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.get(2));
        assertEquals("Invoice tidak ditemukan", ex.getMessage());
    }

    @Test
    void deleteDelegates() {
        service.delete(4);
        verify(invoiceRepo).delete(4);
    }

    // ---------- save ----------

    @Test
    void saveComputesTotalsAndSkipsBlankItems() {
        Invoice inv = new Invoice();
        inv.setTaxPercent(new BigDecimal("10"));
        inv.setDiscount(new BigDecimal("5"));
        List<InvoiceItem> items = List.of(
                item("Desain", "2", "100"),
                item("Gratisan", null, null),
                item(null, "1", "999"),
                item("   ", "1", "999"));

        Invoice saved = service.save(inv, items);

        assertSame(inv, saved);
        assertAmount("200", saved.getSubtotal());
        assertAmount("215", saved.getTotal());          // 200 + 10% - 5
        assertEquals("DRAFT", saved.getStatus());
        assertAmount("0", saved.getAmountPaid());
        assertAmount("200", items.get(0).getLineTotal());
        assertAmount("0", items.get(1).getLineTotal());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<InvoiceItem>> captor = ArgumentCaptor.forClass(List.class);
        verify(invoiceRepo).replaceItems(eq(9), captor.capture());
        assertEquals(2, captor.getValue().size());
    }

    @Test
    void saveHandlesMissingOptionalFields() {
        Invoice inv = new Invoice();
        inv.setTaxPercent(null);
        inv.setDiscount(null);
        inv.setAmountPaid(null);
        inv.setStatus("  ");

        Invoice saved = service.save(inv, List.of(item("Desain", "1", "100")));

        assertAmount("100", saved.getTotal());
        assertAmount("0", saved.getAmountPaid());
        assertEquals("DRAFT", saved.getStatus());
    }

    @Test
    void saveWithZeroTotalKeepsDraft() {
        Invoice inv = new Invoice();
        inv.setStatus("DRAFT");
        Invoice saved = service.save(inv, List.of(item("Gratis", "1", "0")));
        assertAmount("0", saved.getTotal());
        assertEquals("DRAFT", saved.getStatus());
    }

    @Test
    void saveDiscountCannotMakeTotalNegative() {
        Invoice inv = new Invoice();
        inv.setDiscount(new BigDecimal("500"));
        Invoice saved = service.save(inv, List.of(item("Desain", "1", "100")));
        assertAmount("0", saved.getTotal());
    }

    @Test
    void saveMarksFullyPaidInvoiceAsLunas() {
        Invoice inv = new Invoice();
        inv.setStatus("TERKIRIM");
        inv.setAmountPaid(new BigDecimal("500"));
        Invoice saved = service.save(inv, List.of(item("Desain", "1", "100")));
        assertEquals("LUNAS", saved.getStatus());
        assertAmount("100", saved.getAmountPaid());
    }

    @Test
    void saveMarksPartiallyPaidInvoiceAsSebagian() {
        Invoice inv = new Invoice();
        inv.setStatus("TERKIRIM");
        inv.setAmountPaid(new BigDecimal("40"));
        Invoice saved = service.save(inv, List.of(item("Desain", "1", "100")));
        assertEquals("SEBAGIAN", saved.getStatus());
    }

    @Test
    void saveDowngradesLunasAndSebagianWhenNothingPaid() {
        Invoice lunas = new Invoice();
        lunas.setStatus("LUNAS");
        assertEquals("TERKIRIM", service.save(lunas, List.of(item("Desain", "1", "100"))).getStatus());

        Invoice sebagian = new Invoice();
        sebagian.setStatus("SEBAGIAN");
        assertEquals("TERKIRIM", service.save(sebagian, List.of(item("Desain", "1", "100"))).getStatus());
    }

    // ---------- pembayaran ----------

    private Invoice storedInvoice(String status, String total) {
        Invoice inv = new Invoice();
        inv.setId(5);
        inv.setStatus(status);
        inv.setTotal(total == null ? null : new BigDecimal(total));
        when(invoiceRepo.findById(5)).thenReturn(Optional.of(inv));
        return inv;
    }

    @Test
    void addPaymentWithExplicitDateUpdatesStatus() {
        storedInvoice("TERKIRIM", "100");
        when(paymentRepo.sumForInvoice(5)).thenReturn(new BigDecimal("40"));
        LocalDate date = LocalDate.of(2026, 3, 1);

        service.addPayment(5, new BigDecimal("40"), date, "TRANSFER", "DP");

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepo).save(captor.capture());
        Payment p = captor.getValue();
        assertEquals(5, p.getInvoiceId());
        assertEquals(date, p.getPaidAt());
        assertEquals("TRANSFER", p.getMethod());
        assertEquals("DP", p.getNote());
        assertAmount("40", p.getAmount());
        verify(invoiceRepo).updatePaymentStatus(eq(5), any(BigDecimal.class), eq("SEBAGIAN"));
    }

    @Test
    void addPaymentDefaultsDateToToday() {
        storedInvoice("TERKIRIM", "100");
        when(paymentRepo.sumForInvoice(5)).thenReturn(new BigDecimal("100"));

        service.addPayment(5, new BigDecimal("100"), null, null, null);

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepo).save(captor.capture());
        assertEquals(LocalDate.now(), captor.getValue().getPaidAt());
        verify(invoiceRepo).updatePaymentStatus(eq(5), any(BigDecimal.class), eq("LUNAS"));
    }

    @Test
    void addPaymentForUnknownInvoiceFails() {
        when(invoiceRepo.findById(404)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.addPayment(404, BigDecimal.ONE, null, null, null));
        verify(paymentRepo, never()).save(any(Payment.class));
    }

    @Test
    void addPaymentToleratesMissingSumAndStatus() {
        Invoice inv = storedInvoice(null, null);
        when(paymentRepo.sumForInvoice(5)).thenReturn(null);

        service.addPayment(5, BigDecimal.ONE, null, null, null);

        assertEquals("DRAFT", inv.getStatus());
        verify(invoiceRepo).updatePaymentStatus(eq(5), any(), eq("DRAFT"));
    }

    @Test
    void deletePaymentRecalculatesInvoice() {
        storedInvoice("SEBAGIAN", "100");
        when(paymentRepo.sumForInvoice(5)).thenReturn(BigDecimal.ZERO);

        service.deletePayment(3, 5);

        verify(paymentRepo).delete(3);
        verify(invoiceRepo).updatePaymentStatus(eq(5), any(BigDecimal.class), eq("TERKIRIM"));
    }

    // ---------- markSent ----------

    @Test
    void markSentOnlyAffectsDraft() {
        Invoice draft = new Invoice();
        draft.setStatus("DRAFT");
        draft.setAmountPaid(BigDecimal.ZERO);
        when(invoiceRepo.findById(1)).thenReturn(Optional.of(draft));
        service.markSent(1);
        verify(invoiceRepo).updatePaymentStatus(1, BigDecimal.ZERO, "TERKIRIM");

        Invoice sent = new Invoice();
        sent.setStatus("TERKIRIM");
        when(invoiceRepo.findById(2)).thenReturn(Optional.of(sent));
        service.markSent(2);
        verify(invoiceRepo, never()).updatePaymentStatus(eq(2), any(), anyString());
        verify(invoiceRepo, never()).updatePaymentStatus(anyInt(), any(), eq("LUNAS"));
        verify(invoiceRepo, never()).replaceItems(anyInt(), anyList());
    }
}
