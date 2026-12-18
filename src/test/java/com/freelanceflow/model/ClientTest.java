package com.freelanceflow.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientTest {

    @Test
    void displayNameWithoutCompany() {
        Client c = new Client();
        c.setName("Budi");
        assertEquals("Budi", c.getDisplayName());
    }

    @Test
    void displayNameWithBlankCompany() {
        Client c = new Client();
        c.setName("Budi");
        c.setCompany("   ");
        assertEquals("Budi", c.getDisplayName());
    }

    @Test
    void displayNameWithCompany() {
        Client c = new Client();
        c.setName("Budi");
        c.setCompany("Acme");
        assertEquals("Budi (Acme)", c.getDisplayName());
    }
}
