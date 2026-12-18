package com.freelanceflow.controller;

import com.freelanceflow.model.Invoice;
import com.freelanceflow.model.Payment;
import com.freelanceflow.repository.InvoiceRepository;
import com.freelanceflow.repository.PaymentRepository;
import com.freelanceflow.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ui.ExtendedModelMap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class DashboardControllerTest {

    @Test
    void dashboardShowsSummaryOverdueAndRecentPayments() {
        DashboardService service = Mockito.mock(DashboardService.class);
        InvoiceRepository invoices = Mockito.mock(InvoiceRepository.class);
        PaymentRepository payments = Mockito.mock(PaymentRepository.class);
        Map<String, Object> summary = Map.of("clientCount", 1);
        List<Invoice> overdue = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            overdue.add(new Invoice());
        }
        List<Payment> recent = List.of(new Payment());
        when(service.summary()).thenReturn(summary);
        when(invoices.findOverdue()).thenReturn(overdue);
        when(payments.findRecent(5)).thenReturn(recent);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = new DashboardController(service, invoices, payments).dashboard(model);

        assertEquals("dashboard", view);
        assertEquals(summary, model.getAttribute("s"));
        assertEquals(5, ((List<?>) model.getAttribute("overdueInvoices")).size());
        assertEquals(recent, model.getAttribute("recentPayments"));
        assertEquals("dashboard", model.getAttribute("activePage"));
    }
}
