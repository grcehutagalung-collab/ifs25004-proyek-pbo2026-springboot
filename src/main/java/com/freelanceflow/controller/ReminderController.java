package com.freelanceflow.controller;

import com.freelanceflow.model.Invoice;
import com.freelanceflow.service.InvoiceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/reminders")
public class ReminderController {
    private final InvoiceService invoiceService;

    public ReminderController(InvoiceService invoiceService) { this.invoiceService = invoiceService; }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("pageTitle", "Pengingat Telat");
        model.addAttribute("activePage", "reminders");
        List<Invoice> overdue = invoiceService.overdue();
        // enrich with days late
        List<ReminderRow> rows = overdue.stream().map(inv -> {
            long days = ChronoUnit.DAYS.between(inv.getDueDate(), LocalDate.now());
            String msg = buildMessage(inv, days);
            return new ReminderRow(inv, days, msg);
        }).toList();
        model.addAttribute("rows", rows);
        BigDecimal totalOverdue = overdue.stream().map(Invoice::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("totalOverdue", totalOverdue);
        model.addAttribute("overdueCount", overdue.size());
        return "reminders";
    }

    private String buildMessage(Invoice inv, long days) {
        String name = inv.getClientName() != null ? inv.getClientName() : "Kak";
        return "Halo " + name + ", semoga sehat selalu. " +
                "Saya mau mengingatkan dengan sopan terkait invoice " + inv.getInvoiceNumber() +
                " sebesar Rp " + format(inv.getBalance()) +
                " yang sudah jatuh tempo " + days + " hari lalu (" + inv.getDueDate() + "). " +
                "Jika sudah melakukan pembayaran, mohon abaikan pesan ini. " +
                "Kalau ada kendala, saya siap diskusi solusi pembayarannya. Terima kasih 🙏";
    }

    private String format(BigDecimal v) {
        return String.format(Locale.US, "%,.0f", v).replace(',', '.');
    }

    public record ReminderRow(Invoice invoice, long daysLate, String message) {}
}
