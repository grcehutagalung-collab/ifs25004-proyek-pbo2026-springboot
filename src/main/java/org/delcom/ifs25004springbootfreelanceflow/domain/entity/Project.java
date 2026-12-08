package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Project(Integer id, Integer clientId, String title, String description, BigDecimal contractValue, LocalDate deadline)
        implements Identifiable<Project> {
    @Override public Project withId(Integer newId) { return new Project(newId, clientId, title, description, contractValue, deadline); }
}
