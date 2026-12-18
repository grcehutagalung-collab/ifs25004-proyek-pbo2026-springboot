package com.freelanceflow.controller;

import com.freelanceflow.model.Invoice;
import com.freelanceflow.model.InvoiceItem;
import com.freelanceflow.service.InvoiceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/invoices")
public class InvoiceController {
    private static final String ATTR_PAGE_TITLE = "pageTitle";
    private static final String ATTR_ACTIVE_PAGE = "activePage";
    private static final String ATTR_INVOICES = "invoices";
    private static final String ATTR_ITEMS = "items";
    private static final String ATTR_ERROR = "error";
    private static final String ATTR_SUCCESS = "success";
    private static final String REDIRECT_INVOICES_PREFIX = "redirect:/invoices/";
    private static final String REDIRECT_INVOICES = "redirect:/invoices";

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) { this.service = service; }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       Model model) {
        model.addAttribute(ATTR_PAGE_TITLE, "Invoice");
        model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_INVOICES);
        model.addAttribute(ATTR_INVOICES, service.list(q, status));
        model.addAttribute("q", q);
        model.addAttribute("status", status == null ? "SEMUA" : status);
        return ATTR_INVOICES;
    }

    @GetMapping("/new")
    public String form(Model model) {
        Invoice inv = new Invoice();
        inv.setInvoiceNumber(service.nextNumber());
        inv.setIssueDate(LocalDate.now());
        inv.setDueDate(LocalDate.now().plusDays(14));
        inv.setStatus("DRAFT");
        model.addAttribute(ATTR_PAGE_TITLE, "Buat Invoice");
        model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_INVOICES);
        model.addAttribute("invoice", inv);
        model.addAttribute(ATTR_ITEMS, List.of(new InvoiceItem()));
        model.addAttribute("clients", service.clients());
        model.addAttribute("projects", service.projects());
        model.addAttribute("formAction", "/invoices");
        return "invoice-form";
    }

    @PostMapping
    public String create(@ModelAttribute Invoice invoice,
                         @RequestParam(value = "itemDesc", required = false) List<String> descs,
                         @RequestParam(value = "itemQty", required = false) List<BigDecimal> qtys,
                         @RequestParam(value = "itemPrice", required = false) List<BigDecimal> prices,
                         RedirectAttributes ra) {
        try {
            List<InvoiceItem> items = buildItems(descs, qtys, prices);
            if (items.isEmpty()) {
                ra.addFlashAttribute(ATTR_ERROR, "Minimal satu item invoice harus diisi.");
                return "redirect:/invoices/new";
            }
            Invoice saved = service.save(invoice, items);
            ra.addFlashAttribute(ATTR_SUCCESS, "Invoice berhasil dibuat.");
            return REDIRECT_INVOICES_PREFIX + saved.getId();
        } catch (Exception e) {
            ra.addFlashAttribute(ATTR_ERROR, "Gagal menyimpan invoice: " + e.getMessage());
            return "redirect:/invoices/new";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable int id, Model model, RedirectAttributes ra) {
        try {
            Invoice inv = service.get(id);
            model.addAttribute(ATTR_PAGE_TITLE, "Invoice " + inv.getInvoiceNumber());
            model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_INVOICES);
            model.addAttribute("inv", inv);
            model.addAttribute(ATTR_ITEMS, service.items(id));
            model.addAttribute("payments", service.payments(id));
            return "invoice-detail";
        } catch (Exception e) {
            ra.addFlashAttribute(ATTR_ERROR, "Invoice tidak ditemukan.");
            return REDIRECT_INVOICES;
        }
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable int id, Model model, RedirectAttributes ra) {
        try {
            Invoice inv = service.get(id);
            List<InvoiceItem> items = service.items(id);
            if (items.isEmpty()) items = List.of(new InvoiceItem());
            model.addAttribute(ATTR_PAGE_TITLE, "Edit Invoice");
            model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_INVOICES);
            model.addAttribute("invoice", inv);
            model.addAttribute(ATTR_ITEMS, items);
            model.addAttribute("clients", service.clients());
            model.addAttribute("projects", service.projects());
            model.addAttribute("formAction", "/invoices/" + id);
            return "invoice-form";
        } catch (Exception e) {
            ra.addFlashAttribute(ATTR_ERROR, "Invoice tidak ditemukan.");
            return REDIRECT_INVOICES;
        }
    }

    @PostMapping("/{id}")
    public String update(@PathVariable int id, @ModelAttribute Invoice invoice,
                         @RequestParam(value = "itemDesc", required = false) List<String> descs,
                         @RequestParam(value = "itemQty", required = false) List<BigDecimal> qtys,
                         @RequestParam(value = "itemPrice", required = false) List<BigDecimal> prices,
                         RedirectAttributes ra) {
        try {
            invoice.setId(id);
            // preserve amountPaid
            Invoice existing = service.get(id);
            invoice.setAmountPaid(existing.getAmountPaid());
            if (invoice.getStatus() == null) invoice.setStatus(existing.getStatus());
            List<InvoiceItem> items = buildItems(descs, qtys, prices);
            if (items.isEmpty()) {
                ra.addFlashAttribute(ATTR_ERROR, "Minimal satu item invoice harus diisi.");
                return REDIRECT_INVOICES_PREFIX + id + "/edit";
            }
            service.save(invoice, items);
            ra.addFlashAttribute(ATTR_SUCCESS, "Invoice diperbarui.");
            return REDIRECT_INVOICES_PREFIX + id;
        } catch (Exception e) {
            ra.addFlashAttribute(ATTR_ERROR, "Gagal memperbarui: " + e.getMessage());
            return REDIRECT_INVOICES_PREFIX + id + "/edit";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes ra) {
        service.delete(id);
        ra.addFlashAttribute(ATTR_SUCCESS, "Invoice dihapus.");
        return REDIRECT_INVOICES;
    }

    @PostMapping("/{id}/mark-sent")
    public String markSent(@PathVariable int id, RedirectAttributes ra) {
        service.markSent(id);
        ra.addFlashAttribute(ATTR_SUCCESS, "Status invoice ditandai sebagai Terkirim.");
        return REDIRECT_INVOICES_PREFIX + id;
    }

    @PostMapping("/{id}/payments")
    public String addPayment(@PathVariable int id,
                             @RequestParam BigDecimal amount,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidAt,
                             @RequestParam(required = false) String method,
                             @RequestParam(required = false) String note,
                             RedirectAttributes ra) {
        try {
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                ra.addFlashAttribute(ATTR_ERROR, "Jumlah pembayaran harus lebih dari 0.");
                return REDIRECT_INVOICES_PREFIX + id;
            }
            service.addPayment(id, amount, paidAt, method, note);
            ra.addFlashAttribute(ATTR_SUCCESS, "Pembayaran berhasil dicatat.");
        } catch (Exception e) {
            ra.addFlashAttribute(ATTR_ERROR, "Gagal mencatat pembayaran: " + e.getMessage());
        }
        return REDIRECT_INVOICES_PREFIX + id;
    }

    @PostMapping("/{id}/payments/{paymentId}/delete")
    public String deletePayment(@PathVariable int id, @PathVariable int paymentId, RedirectAttributes ra) {
        service.deletePayment(paymentId, id);
        ra.addFlashAttribute(ATTR_SUCCESS, "Pembayaran dihapus.");
        return REDIRECT_INVOICES_PREFIX + id;
    }

    private List<InvoiceItem> buildItems(List<String> descs, List<BigDecimal> qtys, List<BigDecimal> prices) {
        List<InvoiceItem> items = new ArrayList<>();
        if (descs == null) return items;
        for (int i = 0; i < descs.size(); i++) {
            String d = descs.get(i);
            if (d == null || d.isBlank()) continue;
            InvoiceItem it = new InvoiceItem();
            it.setDescription(d.trim());
            it.setQuantity(qtys != null && i < qtys.size() && qtys.get(i) != null ? qtys.get(i) : BigDecimal.ONE);
            it.setUnitPrice(prices != null && i < prices.size() && prices.get(i) != null ? prices.get(i) : BigDecimal.ZERO);
            items.add(it);
        }
        return items;
    }
}
