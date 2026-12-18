package com.freelanceflow.service;

import com.freelanceflow.repository.ClientRepository;
import com.freelanceflow.repository.InvoiceRepository;
import com.freelanceflow.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class DashboardService {
    private final ClientRepository clientRepo;
    private final ProjectRepository projectRepo;
    private final InvoiceRepository invoiceRepo;

    public DashboardService(ClientRepository clientRepo, ProjectRepository projectRepo, InvoiceRepository invoiceRepo) {
        this.clientRepo = clientRepo;
        this.projectRepo = projectRepo;
        this.invoiceRepo = invoiceRepo;
    }

    public Map<String, Object> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("clientCount", clientRepo.count());
        m.put("projectActive", projectRepo.countActive());
        m.put("invoiceCount", invoiceRepo.count());
        m.put("totalBilled", invoiceRepo.sumTotal());
        m.put("totalPaid", invoiceRepo.sumPaid());
        m.put("outstanding", invoiceRepo.sumOutstanding());
        m.put("overdueCount", invoiceRepo.countOverdue());
        m.put("overdueAmount", invoiceRepo.sumOverdueAmount());
        BigDecimal billed = invoiceRepo.sumTotal();
        BigDecimal paid = invoiceRepo.sumPaid();
        int pct = billed.compareTo(BigDecimal.ZERO) > 0
                ? paid.multiply(BigDecimal.valueOf(100)).divide(billed, 0, java.math.RoundingMode.HALF_UP).intValue()
                : 0;
        m.put("collectionRate", pct);
        return m;
    }
}
