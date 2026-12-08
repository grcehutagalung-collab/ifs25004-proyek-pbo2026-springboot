package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;

/** Invoice beserta angka turunannya: sudah dibayar, sisa, status efektif, hari telat, dan denda. */
public record InvoiceView(Invoice invoice, BigDecimal paid, BigDecimal remaining, InvoiceStatus status,
                          long daysLate, BigDecimal penalty, boolean paidLate) {}
