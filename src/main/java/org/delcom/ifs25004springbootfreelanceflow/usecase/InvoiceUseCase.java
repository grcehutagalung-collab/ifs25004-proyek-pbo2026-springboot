package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Invoice;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.InvoiceStatus;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.InvoiceView;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Payment;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IInvoiceRepository;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IPaymentRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

public class InvoiceUseCase {
    private static final BigDecimal PENALTY_PER_DAY = new BigDecimal("0.001");
    private static final int PENALTY_MAX_DAYS = 100;

    private final IInvoiceRepository invoices;
    private final IPaymentRepository payments;
    private final Clock clock;

    public InvoiceUseCase(IInvoiceRepository invoices, IPaymentRepository payments, Clock clock) {
        this.invoices = invoices;
        this.payments = payments;
        this.clock = clock;
    }

    public InvoiceView create(Integer projectId, Integer milestoneId, BigDecimal amount, LocalDate dueDate) {
        Validator.required(projectId, "Proyek");
        Validator.positive(amount, "Jumlah invoice");
        Validator.required(dueDate, "Jatuh tempo");
        LocalDate today = LocalDate.now(clock);
        if (dueDate.isBefore(today)) throw new ValidationException("Jatuh tempo tidak boleh sebelum tanggal terbit");
        String number = String.format("INV-%s-%04d", today.format(DateTimeFormatter.ofPattern("yyyyMM")), invoices.findAll().size() + 1);
        return view(invoices.save(new Invoice(null, projectId, milestoneId, number, amount, today, dueDate, InvoiceStatus.DRAFT)));
    }

    public InvoiceView send(Integer id) {
        Invoice i = find(id);
        if (i.status() != InvoiceStatus.DRAFT) throw new ValidationException("Hanya invoice draft yang bisa dikirim");
        return view(invoices.save(withStatus(i, InvoiceStatus.TERKIRIM)));
    }

    public InvoiceView cancel(Integer id) {
        Invoice i = find(id);
        if (!payments.findByInvoiceId(id).isEmpty())
            throw new ValidationException("Invoice yang sudah ada pembayaran tidak bisa dibatalkan");
        return view(invoices.save(withStatus(i, InvoiceStatus.BATAL)));
    }

    public void delete(Integer id) {
        find(id);
        invoices.deleteById(id);
    }

    public InvoiceView get(Integer id) { return view(find(id)); }

    public List<InvoiceView> listByProject(Integer projectId) {
        return invoices.findByProjectId(projectId).stream().map(this::view).toList();
    }

    public InvoiceView view(Invoice inv) {
        List<Payment> paid = payments.findByInvoiceId(inv.id());
        BigDecimal total = paid.stream().map(Payment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remaining = inv.amount().subtract(total).max(BigDecimal.ZERO);
        LocalDate today = LocalDate.now(clock);
        InvoiceStatus status = effective(inv, total, remaining, today);

        long daysLate = status == InvoiceStatus.TELAT ? ChronoUnit.DAYS.between(inv.dueDate(), today) : 0;
        BigDecimal penalty = remaining.multiply(PENALTY_PER_DAY).multiply(BigDecimal.valueOf(Math.min(daysLate, PENALTY_MAX_DAYS)))
                .setScale(2, RoundingMode.HALF_UP);
        boolean paidLate = status == InvoiceStatus.LUNAS && paid.stream().map(Payment::paidDate)
                .max(Comparator.naturalOrder()).map(d -> d.isAfter(inv.dueDate())).orElse(false);
        return new InvoiceView(inv, total, remaining, status, daysLate, penalty, paidLate);
    }

    private InvoiceStatus effective(Invoice inv, BigDecimal paid, BigDecimal remaining, LocalDate today) {
        if (inv.status() == InvoiceStatus.BATAL) return InvoiceStatus.BATAL;
        if (remaining.signum() == 0) return InvoiceStatus.LUNAS;
        if (inv.status() != InvoiceStatus.DRAFT && inv.dueDate().isBefore(today)) return InvoiceStatus.TELAT;
        if (paid.signum() > 0) return InvoiceStatus.DIBAYAR_SEBAGIAN;
        return inv.status();
    }

    private Invoice find(Integer id) {
        return invoices.findById(id).orElseThrow(() -> new EntityNotFoundException("Invoice", id));
    }

    private Invoice withStatus(Invoice i, InvoiceStatus s) {
        return new Invoice(i.id(), i.projectId(), i.milestoneId(), i.number(), i.amount(), i.issueDate(), i.dueDate(), s);
    }
}
