package com.freelanceflow.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PublicControllerTest {

    @Test
    void aboutReturnsAboutView() {
        assertEquals("about", new PublicController().about());
    }
}
