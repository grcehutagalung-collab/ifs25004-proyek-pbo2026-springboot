package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record RadarSummary(BigDecimal totalReceivable, long lateCount, long dueThisWeekCount,
                           BigDecimal incomeThisMonth, BigDecimal expenseThisMonth,
                           Map<String, BigDecimal> aging, List<ClientRisk> riskyClients) {}
