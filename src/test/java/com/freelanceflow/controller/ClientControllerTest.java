package com.freelanceflow.controller;

import com.freelanceflow.model.Client;
import com.freelanceflow.repository.ClientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientControllerTest {
    private ClientRepository repo;
    private ClientController controller;
    private RedirectAttributesModelMap ra;

    @BeforeEach
    void setUp() {
        repo = Mockito.mock(ClientRepository.class);
        controller = new ClientController(repo);
        ra = new RedirectAttributesModelMap();
    }

    private static Client client(String name) {
        Client c = new Client();
        c.setName(name);
        return c;
    }

    @Test
    void listPutsClientsInModel() {
        List<Client> clients = List.of(client("Budi"));
        when(repo.findAll("bu")).thenReturn(clients);
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("clients", controller.list("bu", model));
        assertEquals(clients, model.getAttribute("clients"));
        assertEquals("bu", model.getAttribute("q"));
        assertEquals("clients", model.getAttribute("activePage"));
    }

    @Test
    void formPreparesEmptyClient() {
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("client-form", controller.form(model));
        assertEquals("/clients", model.getAttribute("formAction"));
        assertTrue(model.getAttribute("client") instanceof Client);
    }

    @Test
    void createRejectsMissingOrBlankName() {
        assertEquals("redirect:/clients/new", controller.create(client(null), ra));
        assertEquals("Nama klien wajib diisi.", ra.getFlashAttributes().get("error"));
        assertEquals("redirect:/clients/new", controller.create(client("  "), ra));
        verify(repo, never()).save(Mockito.any(Client.class));
    }

    @Test
    void createSavesValidClient() {
        Client c = client("Budi");
        assertEquals("redirect:/clients", controller.create(c, ra));
        verify(repo).save(c);
        assertEquals("Klien berhasil ditambahkan.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void editShowsExistingClient() {
        Client c = client("Budi");
        when(repo.findById(3)).thenReturn(Optional.of(c));
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("client-form", controller.edit(3, model, ra));
        assertEquals(c, model.getAttribute("client"));
        assertEquals("/clients/3", model.getAttribute("formAction"));
    }

    @Test
    void editRedirectsWhenMissing() {
        when(repo.findById(3)).thenReturn(Optional.empty());
        assertEquals("redirect:/clients", controller.edit(3, new ExtendedModelMap(), ra));
        assertEquals("Klien tidak ditemukan.", ra.getFlashAttributes().get("error"));
    }

    @Test
    void updateRejectsBlankName() {
        assertEquals("redirect:/clients/3/edit", controller.update(3, client(null), ra));
        assertEquals("redirect:/clients/3/edit", controller.update(3, client(" "), ra));
        verify(repo, never()).save(Mockito.any(Client.class));
    }

    @Test
    void updateSavesWithPathId() {
        Client c = client("Budi");
        assertEquals("redirect:/clients", controller.update(3, c, ra));
        assertEquals(3, c.getId());
        verify(repo).save(c);
        assertEquals("Klien berhasil diperbarui.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void deleteReportsSuccess() {
        assertEquals("redirect:/clients", controller.delete(3, ra));
        verify(repo).delete(3);
        assertEquals("Klien dihapus.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void deleteReportsConstraintFailure() {
        doThrow(new IllegalStateException("fk")).when(repo).delete(3);
        assertEquals("redirect:/clients", controller.delete(3, ra));
        assertTrue(String.valueOf(ra.getFlashAttributes().get("error")).contains("tidak bisa dihapus"));
    }
}
