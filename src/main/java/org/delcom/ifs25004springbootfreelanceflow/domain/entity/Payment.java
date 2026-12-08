package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Payment(Integer id, Integer invoiceId, BigDecimal amount, LocalDate paidDate, String note, String proofPath)
        implements Identifiable<Payment> {
    @Override public Payment withId(Integer newId) { return new Payment(newId, invoiceId, amount, paidDate, note, proofPath); }
}
