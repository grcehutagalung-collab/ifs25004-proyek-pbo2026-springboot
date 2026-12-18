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
    private final InvoiceService service;

    public InvoiceController(InvoiceService service) { this.service = service; }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       Model model) {
        model.addAttribute("pageTitle", "Invoice");
        model.addAttribute("activePage", "invoices");
        model.addAttribute("invoices", service.list(q, status));
        model.addAttribute("q", q);
        model.addAttribute("status", status == null ? "SEMUA" : status);
        return "invoices";
    }

    @GetMapping("/new")
    public String form(Model model) {
        Invoice inv = new Invoice();
        inv.setInvoiceNumber(service.nextNumber());
        inv.setIssueDate(LocalDate.now());
        inv.setDueDate(LocalDate.now().plusDays(14));
        inv.setStatus("DRAFT");
        model.addAttribute("pageTitle", "Buat Invoice");
        model.addAttribute("activePage", "invoices");
        model.addAttribute("invoice", inv);
        model.addAttribute("items", List.of(new InvoiceItem()));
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
                ra.addFlashAttribute("error", "Minimal satu item invoice harus diisi.");
                return "redirect:/invoices/new";
            }
            Invoice saved = service.save(invoice, items);
            ra.addFlashAttribute("success", "Invoice berhasil dibuat.");
            return "redirect:/invoices/" + saved.getId();
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal menyimpan invoice: " + e.getMessage());
            return "redirect:/invoices/new";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable int id, Model model, RedirectAttributes ra) {
        try {
            Invoice inv = service.get(id);
            model.addAttribute("pageTitle", "Invoice " + inv.getInvoiceNumber());
            model.addAttribute("activePage", "invoices");
            model.addAttribute("inv", inv);
            model.addAttribute("items", service.items(id));
            model.addAttribute("payments", service.payments(id));
            return "invoice-detail";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Invoice tidak ditemukan.");
            return "redirect:/invoices";
        }
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable int id, Model model, RedirectAttributes ra) {
        try {
            Invoice inv = service.get(id);
            List<InvoiceItem> items = service.items(id);
            if (items.isEmpty()) items = List.of(new InvoiceItem());
            model.addAttribute("pageTitle", "Edit Invoice");
            model.addAttribute("activePage", "invoices");
            model.addAttribute("invoice", inv);
            model.addAttribute("items", items);
            model.addAttribute("clients", service.clients());
            model.addAttribute("projects", service.projects());
            model.addAttribute("formAction", "/invoices/" + id);
            return "invoice-form";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Invoice tidak ditemukan.");
            return "redirect:/invoices";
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
                ra.addFlashAttribute("error", "Minimal satu item invoice harus diisi.");
                return "redirect:/invoices/" + id + "/edit";
            }
            service.save(invoice, items);
            ra.addFlashAttribute("success", "Invoice diperbarui.");
            return "redirect:/invoices/" + id;
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal memperbarui: " + e.getMessage());
            return "redirect:/invoices/" + id + "/edit";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes ra) {
        service.delete(id);
        ra.addFlashAttribute("success", "Invoice dihapus.");
        return "redirect:/invoices";
    }

    @PostMapping("/{id}/mark-sent")
    public String markSent(@PathVariable int id, RedirectAttributes ra) {
        service.markSent(id);
        ra.addFlashAttribute("success", "Status invoice ditandai sebagai Terkirim.");
        return "redirect:/invoices/" + id;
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
                ra.addFlashAttribute("error", "Jumlah pembayaran harus lebih dari 0.");
                return "redirect:/invoices/" + id;
            }
            service.addPayment(id, amount, paidAt, method, note);
            ra.addFlashAttribute("success", "Pembayaran berhasil dicatat.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Gagal mencatat pembayaran: " + e.getMessage());
        }
        return "redirect:/invoices/" + id;
    }

    @PostMapping("/{id}/payments/{paymentId}/delete")
    public String deletePayment(@PathVariable int id, @PathVariable int paymentId, RedirectAttributes ra) {
        service.deletePayment(paymentId, id);
        ra.addFlashAttribute("success", "Pembayaran dihapus.");
        return "redirect:/invoices/" + id;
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
