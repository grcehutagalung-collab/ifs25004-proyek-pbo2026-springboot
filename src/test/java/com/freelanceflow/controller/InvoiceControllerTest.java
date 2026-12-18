package com.freelanceflow.controller;

import com.freelanceflow.model.Client;
import com.freelanceflow.model.Invoice;
import com.freelanceflow.model.InvoiceItem;
import com.freelanceflow.model.Payment;
import com.freelanceflow.model.Project;
import com.freelanceflow.service.InvoiceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvoiceControllerTest {
    private InvoiceService service;
    private InvoiceController controller;
    private RedirectAttributesModelMap ra;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(InvoiceService.class);
        controller = new InvoiceController(service);
        ra = new RedirectAttributesModelMap();
    }

    private static Invoice invoice(Integer id, String number) {
        Invoice inv = new Invoice();
        inv.setId(id);
        inv.setInvoiceNumber(number);
        inv.setStatus("TERKIRIM");
        inv.setAmountPaid(new BigDecimal("25"));
        return inv;
    }

    @SuppressWarnings("unchecked")
    private List<InvoiceItem> savedItems(Invoice expectedInvoice) {
        ArgumentCaptor<List<InvoiceItem>> captor = ArgumentCaptor.forClass(List.class);
        verify(service).save(eq(expectedInvoice), captor.capture());
        return captor.getValue();
    }

    // ---------- list & form ----------

    @Test
    void listDefaultsStatusToSemua() {
        List<Invoice> invoices = List.of(invoice(1, "INV-1"));
        when(service.list(null, null)).thenReturn(invoices);
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("invoices", controller.list(null, null, model));
        assertEquals(invoices, model.getAttribute("invoices"));
        assertEquals("SEMUA", model.getAttribute("status"));
    }

    @Test
    void listKeepsGivenFilters() {
        when(service.list("inv", "LUNAS")).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("invoices", controller.list("inv", "LUNAS", model));
        assertEquals("LUNAS", model.getAttribute("status"));
        assertEquals("inv", model.getAttribute("q"));
    }

    @Test
    void formPreparesDraftInvoice() {
        List<Client> clients = List.of(new Client());
        List<Project> projects = List.of(new Project());
        when(service.nextNumber()).thenReturn("INV-2026-0001");
        when(service.clients()).thenReturn(clients);
        when(service.projects()).thenReturn(projects);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("invoice-form", controller.form(model));

        Invoice inv = (Invoice) model.getAttribute("invoice");
        assertEquals("INV-2026-0001", inv.getInvoiceNumber());
        assertEquals("DRAFT", inv.getStatus());
        assertEquals(LocalDate.now(), inv.getIssueDate());
        assertEquals(LocalDate.now().plusDays(14), inv.getDueDate());
        assertEquals(1, ((List<?>) model.getAttribute("items")).size());
        assertEquals(clients, model.getAttribute("clients"));
        assertEquals(projects, model.getAttribute("projects"));
        assertEquals("/invoices", model.getAttribute("formAction"));
    }

    // ---------- create ----------

    @Test
    void createWithoutItemsIsRejected() {
        assertEquals("redirect:/invoices/new", controller.create(new Invoice(), null, null, null, ra));
        assertEquals("Minimal satu item invoice harus diisi.", ra.getFlashAttributes().get("error"));
        verify(service, never()).save(any(Invoice.class), anyList());
    }

    @Test
    void createWithOnlyBlankDescriptionsIsRejected() {
        List<String> descs = Arrays.asList(null, "   ");
        assertEquals("redirect:/invoices/new", controller.create(new Invoice(), descs, null, null, ra));
    }

    @Test
    void createBuildsItemsWithDefaults() {
        Invoice inv = new Invoice();
        Invoice saved = invoice(12, "INV-12");
        when(service.save(eq(inv), anyList())).thenReturn(saved);
        List<String> descs = Arrays.asList(" Desain ", null, "Revisi", "Hosting");
        List<BigDecimal> qtys = Arrays.asList(new BigDecimal("2"), null, null);
        List<BigDecimal> prices = Arrays.asList(new BigDecimal("100"), null, null);

        assertEquals("redirect:/invoices/12", controller.create(inv, descs, qtys, prices, ra));

        List<InvoiceItem> items = savedItems(inv);
        assertEquals(3, items.size());
        assertEquals("Desain", items.get(0).getDescription());
        assertEquals(0, new BigDecimal("2").compareTo(items.get(0).getQuantity()));
        assertEquals(0, new BigDecimal("100").compareTo(items.get(0).getUnitPrice()));
        assertEquals("Revisi", items.get(1).getDescription());
        assertEquals(0, BigDecimal.ONE.compareTo(items.get(1).getQuantity()));      // qty null -> 1
        assertEquals(0, BigDecimal.ZERO.compareTo(items.get(1).getUnitPrice()));    // harga null -> 0
        assertEquals("Hosting", items.get(2).getDescription());
        assertEquals(0, BigDecimal.ONE.compareTo(items.get(2).getQuantity()));      // di luar ukuran list qty
        assertEquals(0, BigDecimal.ZERO.compareTo(items.get(2).getUnitPrice()));    // di luar ukuran list harga
        assertEquals("Invoice berhasil dibuat.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void createWithoutQuantityAndPriceLists() {
        Invoice inv = new Invoice();
        when(service.save(eq(inv), anyList())).thenReturn(invoice(1, "INV-1"));
        controller.create(inv, List.of("Desain"), null, null, ra);
        InvoiceItem item = savedItems(inv).get(0);
        assertEquals(0, BigDecimal.ONE.compareTo(item.getQuantity()));
        assertEquals(0, BigDecimal.ZERO.compareTo(item.getUnitPrice()));
    }

    @Test
    void createReportsServiceFailure() {
        Invoice inv = new Invoice();
        when(service.save(eq(inv), anyList())).thenThrow(new IllegalStateException("db down"));
        assertEquals("redirect:/invoices/new", controller.create(inv, List.of("Desain"), null, null, ra));
        assertEquals("Gagal menyimpan invoice: db down", ra.getFlashAttributes().get("error"));
    }

    // ---------- detail & edit ----------

    @Test
    void detailShowsInvoiceItemsAndPayments() {
        Invoice inv = invoice(5, "INV-5");
        List<InvoiceItem> items = List.of(new InvoiceItem());
        List<Payment> payments = List.of(new Payment());
        when(service.get(5)).thenReturn(inv);
        when(service.items(5)).thenReturn(items);
        when(service.payments(5)).thenReturn(payments);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("invoice-detail", controller.detail(5, model, ra));

        assertEquals("Invoice INV-5", model.getAttribute("pageTitle"));
        assertEquals(inv, model.getAttribute("inv"));
        assertEquals(items, model.getAttribute("items"));
        assertEquals(payments, model.getAttribute("payments"));
    }

    @Test
    void detailRedirectsWhenMissing() {
        when(service.get(5)).thenThrow(new IllegalArgumentException("Invoice tidak ditemukan"));
        assertEquals("redirect:/invoices", controller.detail(5, new ExtendedModelMap(), ra));
        assertEquals("Invoice tidak ditemukan.", ra.getFlashAttributes().get("error"));
    }

    @Test
    void editShowsFormWithExistingItems() {
        Invoice inv = invoice(5, "INV-5");
        List<InvoiceItem> items = List.of(new InvoiceItem(), new InvoiceItem());
        when(service.get(5)).thenReturn(inv);
        when(service.items(5)).thenReturn(items);
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("invoice-form", controller.edit(5, model, ra));

        assertEquals(items, model.getAttribute("items"));
        assertEquals("/invoices/5", model.getAttribute("formAction"));
    }

    @Test
    void editAddsEmptyRowWhenInvoiceHasNoItems() {
        when(service.get(5)).thenReturn(invoice(5, "INV-5"));
        when(service.items(5)).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("invoice-form", controller.edit(5, model, ra));

        assertEquals(1, ((List<?>) model.getAttribute("items")).size());
    }

    @Test
    void editRedirectsWhenMissing() {
        when(service.get(5)).thenThrow(new IllegalArgumentException("x"));
        assertEquals("redirect:/invoices", controller.edit(5, new ExtendedModelMap(), ra));
        assertEquals("Invoice tidak ditemukan.", ra.getFlashAttributes().get("error"));
    }

    // ---------- update ----------

    @Test
    void updatePreservesPaidAmountAndStatus() {
        Invoice existing = invoice(5, "INV-5");
        when(service.get(5)).thenReturn(existing);
        Invoice form = new Invoice();
        form.setStatus(null);

        assertEquals("redirect:/invoices/5", controller.update(5, form, List.of("Desain"), null, null, ra));

        assertEquals(5, form.getId());
        assertEquals(0, new BigDecimal("25").compareTo(form.getAmountPaid()));
        assertEquals("TERKIRIM", form.getStatus());
        verify(service).save(eq(form), anyList());
        assertEquals("Invoice diperbarui.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void updateKeepsStatusFromForm() {
        when(service.get(5)).thenReturn(invoice(5, "INV-5"));
        Invoice form = new Invoice();
        form.setStatus("DRAFT");
        controller.update(5, form, List.of("Desain"), null, null, ra);
        assertEquals("DRAFT", form.getStatus());
    }

    @Test
    void updateWithoutItemsIsRejected() {
        when(service.get(5)).thenReturn(invoice(5, "INV-5"));
        assertEquals("redirect:/invoices/5/edit", controller.update(5, new Invoice(), null, null, null, ra));
        assertEquals("Minimal satu item invoice harus diisi.", ra.getFlashAttributes().get("error"));
        verify(service, never()).save(any(Invoice.class), anyList());
    }

    @Test
    void updateReportsFailure() {
        when(service.get(5)).thenThrow(new IllegalArgumentException("Invoice tidak ditemukan"));
        assertEquals("redirect:/invoices/5/edit",
                controller.update(5, new Invoice(), List.of("Desain"), null, null, ra));
        assertEquals("Gagal memperbarui: Invoice tidak ditemukan", ra.getFlashAttributes().get("error"));
    }

    // ---------- aksi lain ----------

    @Test
    void deleteRemovesInvoice() {
        assertEquals("redirect:/invoices", controller.delete(5, ra));
        verify(service).delete(5);
        assertEquals("Invoice dihapus.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void markSentUpdatesStatus() {
        assertEquals("redirect:/invoices/5", controller.markSent(5, ra));
        verify(service).markSent(5);
    }

    @Test
    void addPaymentRejectsNonPositiveAmounts() {
        assertEquals("redirect:/invoices/5", controller.addPayment(5, null, null, null, null, ra));
        assertEquals("redirect:/invoices/5", controller.addPayment(5, BigDecimal.ZERO, null, null, null, ra));
        assertEquals("redirect:/invoices/5", controller.addPayment(5, new BigDecimal("-1"), null, null, null, ra));
        assertEquals("Jumlah pembayaran harus lebih dari 0.", ra.getFlashAttributes().get("error"));
        verify(service, never()).addPayment(Mockito.anyInt(), any(), any(), any(), any());
    }

    @Test
    void addPaymentRecordsPayment() {
        LocalDate date = LocalDate.of(2026, 3, 1);
        assertEquals("redirect:/invoices/5",
                controller.addPayment(5, new BigDecimal("40"), date, "TRANSFER", "DP", ra));
        verify(service).addPayment(5, new BigDecimal("40"), date, "TRANSFER", "DP");
        assertEquals("Pembayaran berhasil dicatat.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void addPaymentReportsFailure() {
        doThrow(new IllegalArgumentException("Invoice tidak ditemukan"))
                .when(service).addPayment(5, BigDecimal.TEN, null, null, null);
        assertEquals("redirect:/invoices/5", controller.addPayment(5, BigDecimal.TEN, null, null, null, ra));
        assertTrue(String.valueOf(ra.getFlashAttributes().get("error")).startsWith("Gagal mencatat pembayaran"));
    }

    @Test
    void deletePaymentRemovesPayment() {
        assertEquals("redirect:/invoices/5", controller.deletePayment(5, 8, ra));
        verify(service).deletePayment(8, 5);
        assertEquals("Pembayaran dihapus.", ra.getFlashAttributes().get("success"));
    }
}
