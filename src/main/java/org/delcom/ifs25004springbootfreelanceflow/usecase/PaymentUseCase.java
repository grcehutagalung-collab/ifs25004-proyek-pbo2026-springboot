package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.InvoiceStatus;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.InvoiceView;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Payment;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IPaymentRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class PaymentUseCase {
    private final IPaymentRepository payments;
    private final InvoiceUseCase invoices;
    private final Clock clock;

    public PaymentUseCase(IPaymentRepository payments, InvoiceUseCase invoices, Clock clock) {
        this.payments = payments;
        this.invoices = invoices;
        this.clock = clock;
    }

    /** Mencatat pembayaran (termasuk DP/cicilan). Tidak boleh melebihi sisa tagihan. */
    public Payment record(Integer invoiceId, BigDecimal amount, String note, String proofPath) {
        InvoiceView v = invoices.get(invoiceId);
        if (v.status() == InvoiceStatus.BATAL) throw new ValidationException("Invoice sudah dibatalkan");
        Validator.positive(amount, "Jumlah pembayaran");
        if (amount.compareTo(v.remaining()) > 0)
            throw new ValidationException("Pembayaran melebihi sisa tagihan (sisa " + v.remaining().toPlainString() + ")");
        return payments.save(new Payment(null, invoiceId, amount, LocalDate.now(clock), note, proofPath));
    }

    public void delete(Integer id) {
        payments.findById(id).orElseThrow(() -> new EntityNotFoundException("Pembayaran", id));
        payments.deleteById(id);
    }

    public List<Payment> listByInvoice(Integer invoiceId) { return payments.findByInvoiceId(invoiceId); }
}
