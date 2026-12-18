package com.freelanceflow.controller;

import com.freelanceflow.model.Invoice;
import com.freelanceflow.service.InvoiceService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ui.ExtendedModelMap;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class ReminderControllerTest {

    private static Invoice overdue(String number, String clientName, String total, String paid, int daysLate) {
        Invoice inv = new Invoice();
        inv.setInvoiceNumber(number);
        inv.setClientName(clientName);
        inv.setTotal(new BigDecimal(total));
        inv.setAmountPaid(new BigDecimal(paid));
        inv.setDueDate(LocalDate.now().minusDays(daysLate));
        return inv;
    }

    @Test
    @SuppressWarnings("unchecked")
    void pageBuildsReminderRowsAndTotals() {
        InvoiceService service = Mockito.mock(InvoiceService.class);
        when(service.overdue()).thenReturn(List.of(
                overdue("INV-1", "Budi", "1500000", "0", 3),
                overdue("INV-2", null, "500000", "200000", 10)));
        ExtendedModelMap model = new ExtendedModelMap();

        assertEquals("reminders", new ReminderController(service).page(model));

        List<ReminderController.ReminderRow> rows =
                (List<ReminderController.ReminderRow>) model.getAttribute("rows");
        assertEquals(2, rows.size());
        assertEquals(3, rows.get(0).daysLate());
        assertTrue(rows.get(0).message().startsWith("Halo Budi,"));
        assertTrue(rows.get(0).message().contains("INV-1"));
        assertTrue(rows.get(0).message().contains("Rp 1.500.000"));
        assertTrue(rows.get(0).message().contains("3 hari"));
        assertTrue(rows.get(1).message().startsWith("Halo Kak,"));
        assertTrue(rows.get(1).message().contains("Rp 300.000"));
        assertEquals("INV-1", rows.get(0).invoice().getInvoiceNumber());
        assertEquals(0, new BigDecimal("1800000").compareTo((BigDecimal) model.getAttribute("totalOverdue")));
        assertEquals(2, model.getAttribute("overdueCount"));
    }

    @Test
    void pageWithNoOverdueInvoices() {
        InvoiceService service = Mockito.mock(InvoiceService.class);
        when(service.overdue()).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();

        new ReminderController(service).page(model);

        assertEquals(0, ((List<?>) model.getAttribute("rows")).size());
        assertEquals(BigDecimal.ZERO, model.getAttribute("totalOverdue"));
        assertEquals(0, model.getAttribute("overdueCount"));
    }
}
