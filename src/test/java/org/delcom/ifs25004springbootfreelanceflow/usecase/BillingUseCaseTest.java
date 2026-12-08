package org.delcom.ifs25004springbootfreelanceflow.usecase;

import static org.delcom.ifs25004springbootfreelanceflow.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.adapter.repository.InMemoryRepositories;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BillingUseCaseTest {
    private InMemoryRepositories.Invoices invoiceRepo;
    private InMemoryRepositories.Payments paymentRepo;
    private InvoiceUseCase invoices;
    private PaymentUseCase payments;
    private ExpenseUseCase expenses;

    @BeforeEach void setUp() {
        invoiceRepo = new InMemoryRepositories.Invoices();
        paymentRepo = new InMemoryRepositories.Payments();
        invoices = new InvoiceUseCase(invoiceRepo, paymentRepo, CLOCK);
        payments = new PaymentUseCase(paymentRepo, invoices, CLOCK);
        expenses = new ExpenseUseCase(new InMemoryRepositories.Expenses(), CLOCK);
    }

    private Invoice raw(String amount, LocalDate due, InvoiceStatus status) {
        return invoiceRepo.save(new Invoice(null, 1, null, "X", bd(amount), TODAY.minusDays(60), due, status));
    }

    @Test void createValidatesAndNumbers() {
        assertThrows(ValidationException.class, () -> invoices.create(null, null, bd("1"), TODAY));
        assertThrows(ValidationException.class, () -> invoices.create(1, null, bd("0"), TODAY));
        assertThrows(ValidationException.class, () -> invoices.create(1, null, bd("1"), null));
        assertThrows(ValidationException.class, () -> invoices.create(1, null, bd("1"), TODAY.minusDays(1)));
        InvoiceView v = invoices.create(1, 5, bd("1000"), TODAY.plusDays(7));
        assertEquals("INV-202612-0001", v.invoice().number());
        assertEquals(InvoiceStatus.DRAFT, v.status());
        assertEquals("INV-202612-0002", invoices.create(1, null, bd("1"), TODAY).invoice().number());
        assertEquals(2, invoices.listByProject(1).size());
    }

    @Test void sendCancelDelete() {
        Integer id = invoices.create(1, null, bd("1000"), TODAY.plusDays(7)).invoice().id();
        assertEquals(InvoiceStatus.TERKIRIM, invoices.send(id).status());
        assertThrows(ValidationException.class, () -> invoices.send(id));
        assertThrows(EntityNotFoundException.class, () -> invoices.send(99));
        assertEquals(InvoiceStatus.BATAL, invoices.cancel(id).status());
        Integer paidId = raw("100", TODAY.plusDays(3), InvoiceStatus.TERKIRIM).id();
        payments.record(paidId, bd("10"), null, null);
        assertThrows(ValidationException.class, () -> invoices.cancel(paidId));
        invoices.delete(id);
        assertThrows(EntityNotFoundException.class, () -> invoices.delete(id));
        assertThrows(EntityNotFoundException.class, () -> invoices.get(id));
    }

    @Test void statusLifecycleWithPayments() {
        Integer id = raw("1000", TODAY.plusDays(7), InvoiceStatus.TERKIRIM).id();
        assertEquals(InvoiceStatus.TERKIRIM, invoices.get(id).status());
        payments.record(id, bd("400"), "DP", null);
        InvoiceView partial = invoices.get(id);
        assertEquals(InvoiceStatus.DIBAYAR_SEBAGIAN, partial.status());
        assertMoney("600", partial.remaining());
        payments.record(id, bd("600"), null, "/uploads/bukti.png");
        InvoiceView done = invoices.get(id);
        assertEquals(InvoiceStatus.LUNAS, done.status());
        assertFalse(done.paidLate());
        assertEquals(2, payments.listByInvoice(id).size());
    }

    @Test void lateInvoiceHasDaysAndPenalty() {
        InvoiceView late = invoices.get(raw("1000", TODAY.minusDays(18), InvoiceStatus.TERKIRIM).id());
        assertEquals(InvoiceStatus.TELAT, late.status());
        assertEquals(18, late.daysLate());
        assertMoney("18.00", late.penalty());
        InvoiceView capped = invoices.get(raw("1000", TODAY.minusDays(341), InvoiceStatus.TERKIRIM).id());
        assertMoney("100.00", capped.penalty());
        assertEquals(InvoiceStatus.DRAFT, invoices.get(raw("1000", TODAY.minusDays(5), InvoiceStatus.DRAFT).id()).status());
    }

    @Test void paidLateAndZeroAmountInvoices() {
        Integer lateId = raw("100", TODAY.minusDays(20), InvoiceStatus.TERKIRIM).id();
        paymentRepo.save(new Payment(null, lateId, bd("100"), TODAY.minusDays(7), null, null));
        InvoiceView v = invoices.get(lateId);
        assertEquals(InvoiceStatus.LUNAS, v.status());
        assertTrue(v.paidLate());
        Integer onTimeId = raw("100", TODAY.minusDays(20), InvoiceStatus.TERKIRIM).id();
        paymentRepo.save(new Payment(null, onTimeId, bd("100"), TODAY.minusDays(25), null, null));
        assertFalse(invoices.get(onTimeId).paidLate());
        InvoiceView zero = invoices.get(raw("0", TODAY, InvoiceStatus.TERKIRIM).id());
        assertEquals(InvoiceStatus.LUNAS, zero.status());
        assertFalse(zero.paidLate());
    }

    @Test void paymentValidation() {
        Integer id = raw("100", TODAY.plusDays(3), InvoiceStatus.TERKIRIM).id();
        assertThrows(EntityNotFoundException.class, () -> payments.record(99, bd("1"), null, null));
        assertThrows(ValidationException.class, () -> payments.record(id, bd("0"), null, null));
        ValidationException e = assertThrows(ValidationException.class, () -> payments.record(id, bd("101"), null, null));
        assertTrue(e.getMessage().contains("sisa 100"));
        Integer cancelled = raw("100", TODAY.plusDays(3), InvoiceStatus.BATAL).id();
        assertThrows(ValidationException.class, () -> payments.record(cancelled, bd("1"), null, null));
        Payment p = payments.record(id, bd("100"), null, null);
        assertEquals(TODAY, p.paidDate());
        payments.delete(p.id());
        assertThrows(EntityNotFoundException.class, () -> payments.delete(p.id()));
    }

    @Test void expenses() {
        Expense a = expenses.add(1, " Hosting ", bd("50000"), null, "n");
        assertEquals(TODAY, a.expenseDate());
        assertEquals("Hosting", a.category());
        Expense b = expenses.add(1, "Domain", bd("1"), TODAY.minusDays(3), null);
        assertEquals(TODAY.minusDays(3), b.expenseDate());
        assertThrows(ValidationException.class, () -> expenses.add(null, "X", bd("1"), null, null));
        assertThrows(ValidationException.class, () -> expenses.add(1, "", bd("1"), null, null));
        assertThrows(ValidationException.class, () -> expenses.add(1, "X", bd("0"), null, null));
        assertEquals(2, expenses.listByProject(1).size());
        expenses.delete(a.id());
        assertThrows(EntityNotFoundException.class, () -> expenses.delete(a.id()));
    }
}
