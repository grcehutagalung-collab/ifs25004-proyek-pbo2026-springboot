package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Milestone(Integer id, Integer projectId, String title, String steps, BigDecimal amount,
                        LocalDate deadline, boolean done, int estimatedHours) implements Identifiable<Milestone> {
    @Override public Milestone withId(Integer newId) {
        return new Milestone(newId, projectId, title, steps, amount, deadline, done, estimatedHours);
    }
}
