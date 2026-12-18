package com.freelanceflow.service;

import com.freelanceflow.model.*;
import com.freelanceflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class InvoiceService {
    private static final String STATUS_DRAFT = "DRAFT";

    private final InvoiceRepository invoiceRepo;
    private final PaymentRepository paymentRepo;
    private final ClientRepository clientRepo;
    private final ProjectRepository projectRepo;

    public InvoiceService(InvoiceRepository invoiceRepo, PaymentRepository paymentRepo,
                          ClientRepository clientRepo, ProjectRepository projectRepo) {
        this.invoiceRepo = invoiceRepo;
        this.paymentRepo = paymentRepo;
        this.clientRepo = clientRepo;
        this.projectRepo = projectRepo;
    }

    public List<Invoice> list(String q, String status) { return invoiceRepo.findAll(q, status); }
    public Invoice get(int id) { return invoiceRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Invoice tidak ditemukan")); }
    public List<InvoiceItem> items(int invoiceId) { return invoiceRepo.findItems(invoiceId); }
    public List<Payment> payments(int invoiceId) { return paymentRepo.findByInvoice(invoiceId); }
    public List<Client> clients() { return clientRepo.findAll(null); }
    public List<Project> projects() { return projectRepo.findAll(null, null); }
    public String nextNumber() { return invoiceRepo.nextInvoiceNumber(); }

    @Transactional
    public Invoice save(Invoice invoice, List<InvoiceItem> items) {
        // compute totals
        BigDecimal subtotal = BigDecimal.ZERO;
        for (InvoiceItem it : items) {
            if (!hasDescription(it)) continue;
            BigDecimal qty = it.getQuantity() == null ? BigDecimal.ONE : it.getQuantity();
            BigDecimal price = it.getUnitPrice() == null ? BigDecimal.ZERO : it.getUnitPrice();
            it.setLineTotal(qty.multiply(price).setScale(2, RoundingMode.HALF_UP));
            subtotal = subtotal.add(it.getLineTotal());
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxPct = invoice.getTaxPercent() == null ? BigDecimal.ZERO : invoice.getTaxPercent();
        BigDecimal discount = invoice.getDiscount() == null ? BigDecimal.ZERO : invoice.getDiscount();
        BigDecimal tax = subtotal.multiply(taxPct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(tax).subtract(discount).max(BigDecimal.ZERO);

        invoice.setSubtotal(subtotal);
        invoice.setTotal(total);
        if (invoice.getAmountPaid() == null) invoice.setAmountPaid(BigDecimal.ZERO);
        if (invoice.getStatus() == null || invoice.getStatus().isBlank()) invoice.setStatus(STATUS_DRAFT);
        // don't downgrade LUNAS automatically except recalculation
        recalcStatus(invoice);

        Invoice saved = invoiceRepo.save(invoice);
        // filter empty items
        List<InvoiceItem> valid = items.stream().filter(InvoiceService::hasDescription).toList();
        invoiceRepo.replaceItems(saved.getId(), valid);
        return saved;
    }

    @Transactional
    public void addPayment(int invoiceId, BigDecimal amount, LocalDate paidAt, String method, String note) {
        Invoice inv = get(invoiceId);
        Payment p = new Payment();
        p.setInvoiceId(invoiceId);
        p.setAmount(amount);
        p.setPaidAt(paidAt == null ? LocalDate.now() : paidAt);
        p.setMethod(method);
        p.setNote(note);
        paymentRepo.save(p);
        BigDecimal paid = paymentRepo.sumForInvoice(invoiceId);
        inv.setAmountPaid(paid);
        recalcStatus(inv);
        invoiceRepo.updatePaymentStatus(invoiceId, inv.getAmountPaid(), inv.getStatus());
    }

    @Transactional
    public void deletePayment(int paymentId, int invoiceId) {
        paymentRepo.delete(paymentId);
        Invoice inv = get(invoiceId);
        BigDecimal paid = paymentRepo.sumForInvoice(invoiceId);
        inv.setAmountPaid(paid);
        recalcStatus(inv);
        invoiceRepo.updatePaymentStatus(invoiceId, inv.getAmountPaid(), inv.getStatus());
    }

    private static boolean hasDescription(InvoiceItem it) {
        return it.getDescription() != null && !it.getDescription().isBlank();
    }

    private void recalcStatus(Invoice inv) {
        BigDecimal paid = inv.getAmountPaid() == null ? BigDecimal.ZERO : inv.getAmountPaid();
        BigDecimal total = inv.getTotal() == null ? BigDecimal.ZERO : inv.getTotal();
        if (total.compareTo(BigDecimal.ZERO) > 0 && paid.compareTo(total) >= 0) {
            inv.setStatus("LUNAS");
            inv.setAmountPaid(total);
        } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
            inv.setStatus("SEBAGIAN");
        } else if ("LUNAS".equals(inv.getStatus()) || "SEBAGIAN".equals(inv.getStatus())) {
            inv.setStatus("TERKIRIM");
        }
        // overdue is derived in view, but we keep status unless draft
        if (inv.getStatus() == null) inv.setStatus(STATUS_DRAFT);
    }

    public void delete(int id) { invoiceRepo.delete(id); }

    public void markSent(int id) {
        Invoice inv = get(id);
        if (STATUS_DRAFT.equals(inv.getStatus())) {
            invoiceRepo.updatePaymentStatus(id, inv.getAmountPaid(), "TERKIRIM");
        }
    }

    public List<Invoice> overdue() { return invoiceRepo.findOverdue(); }
}
