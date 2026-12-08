package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;

public record MilestoneDraft(String title, String steps, int estimatedHours, BigDecimal suggestedAmount, String reason) {}
