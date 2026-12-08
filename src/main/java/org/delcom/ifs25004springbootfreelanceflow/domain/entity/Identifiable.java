package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

public interface Identifiable<T> {
    Integer id();
    T withId(Integer id);
}
