package org.delcom.ifs25004springbootfreelanceflow.domain.entity;

public record Client(Integer id, Integer userId, String name, String contact, String organization)
        implements Identifiable<Client> {
    @Override public Client withId(Integer newId) { return new Client(newId, userId, name, contact, organization); }
}
