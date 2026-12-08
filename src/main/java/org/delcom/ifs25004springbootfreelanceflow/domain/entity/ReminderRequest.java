package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReminderRequest(String clientName, String projectTitle, String invoiceNumber, BigDecimal remaining,
                              LocalDate dueDate, long daysLate, BigDecimal penalty, String tone) {}
