package com.freelanceflow.controller;

import com.freelanceflow.repository.InvoiceRepository;
import com.freelanceflow.repository.PaymentRepository;
import com.freelanceflow.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    public DashboardController(DashboardService dashboardService, InvoiceRepository invoiceRepository, PaymentRepository paymentRepository) {
        this.dashboardService = dashboardService;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("pageTitle", "Dashboard");
        model.addAttribute("activePage", "dashboard");
        model.addAttribute("s", dashboardService.summary());
        model.addAttribute("overdueInvoices", invoiceRepository.findOverdue().stream().limit(5).toList());
        model.addAttribute("recentPayments", paymentRepository.findRecent(5));
        return "dashboard";
    }
}
