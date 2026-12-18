package com.freelanceflow.service;

import com.freelanceflow.repository.ClientRepository;
import com.freelanceflow.repository.InvoiceRepository;
import com.freelanceflow.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class DashboardServiceTest {
    private ClientRepository clients;
    private ProjectRepository projects;
    private InvoiceRepository invoices;
    private DashboardService service;

    @BeforeEach
    void setUp() {
        clients = Mockito.mock(ClientRepository.class);
        projects = Mockito.mock(ProjectRepository.class);
        invoices = Mockito.mock(InvoiceRepository.class);
        service = new DashboardService(clients, projects, invoices);
        when(clients.count()).thenReturn(3);
        when(projects.countActive()).thenReturn(2);
        when(invoices.count()).thenReturn(5);
        when(invoices.countOverdue()).thenReturn(1);
        when(invoices.sumOutstanding()).thenReturn(new BigDecimal("150"));
        when(invoices.sumOverdueAmount()).thenReturn(new BigDecimal("40"));
    }

    @Test
    void summaryComputesCollectionRate() {
        when(invoices.sumTotal()).thenReturn(new BigDecimal("200"));
        when(invoices.sumPaid()).thenReturn(new BigDecimal("50"));

        Map<String, Object> m = service.summary();

        assertEquals(3, m.get("clientCount"));
        assertEquals(2, m.get("projectActive"));
        assertEquals(5, m.get("invoiceCount"));
        assertEquals(new BigDecimal("200"), m.get("totalBilled"));
        assertEquals(new BigDecimal("50"), m.get("totalPaid"));
        assertEquals(new BigDecimal("150"), m.get("outstanding"));
        assertEquals(1, m.get("overdueCount"));
        assertEquals(new BigDecimal("40"), m.get("overdueAmount"));
        assertEquals(25, m.get("collectionRate"));
    }

    @Test
    void collectionRateRoundsHalfUp() {
        when(invoices.sumTotal()).thenReturn(new BigDecimal("3"));
        when(invoices.sumPaid()).thenReturn(new BigDecimal("2"));
        assertEquals(67, service.summary().get("collectionRate"));
    }

    @Test
    void collectionRateIsZeroWhenNothingBilled() {
        when(invoices.sumTotal()).thenReturn(BigDecimal.ZERO);
        when(invoices.sumPaid()).thenReturn(BigDecimal.ZERO);
        assertEquals(0, service.summary().get("collectionRate"));
    }
}
