package com.freelanceflow.controller;

import com.freelanceflow.model.Client;
import com.freelanceflow.model.Project;
import com.freelanceflow.repository.ClientRepository;
import com.freelanceflow.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjectControllerTest {
    private ProjectRepository repo;
    private ClientRepository clientRepo;
    private ProjectController controller;
    private RedirectAttributesModelMap ra;

    @BeforeEach
    void setUp() {
        repo = Mockito.mock(ProjectRepository.class);
        clientRepo = Mockito.mock(ClientRepository.class);
        controller = new ProjectController(repo, clientRepo);
        ra = new RedirectAttributesModelMap();
    }

    private static Project project(String name, Integer clientId, String status) {
        Project p = new Project();
        p.setName(name);
        p.setClientId(clientId);
        p.setStatus(status);
        return p;
    }

    @Test
    void listDefaultsStatusToSemua() {
        List<Project> projects = List.of(project("Logo", 1, "AKTIF"));
        when(repo.findAll(null, null)).thenReturn(projects);
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("projects", controller.list(null, null, model));
        assertEquals(projects, model.getAttribute("projects"));
        assertEquals("SEMUA", model.getAttribute("status"));
    }

    @Test
    void listKeepsGivenStatus() {
        when(repo.findAll("lo", "AKTIF")).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("projects", controller.list("lo", "AKTIF", model));
        assertEquals("AKTIF", model.getAttribute("status"));
        assertEquals("lo", model.getAttribute("q"));
    }

    @Test
    void formLoadsClients() {
        List<Client> clients = List.of(new Client());
        when(clientRepo.findAll(null)).thenReturn(clients);
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("project-form", controller.form(model));
        assertEquals(clients, model.getAttribute("clients"));
        assertEquals("/projects", model.getAttribute("formAction"));
        assertTrue(model.getAttribute("project") instanceof Project);
    }

    @Test
    void createRejectsInvalidInput() {
        assertEquals("redirect:/projects/new", controller.create(project(null, 1, "AKTIF"), ra));
        assertEquals("redirect:/projects/new", controller.create(project(" ", 1, "AKTIF"), ra));
        assertEquals("redirect:/projects/new", controller.create(project("Logo", null, "AKTIF"), ra));
        assertEquals("Nama proyek dan klien wajib diisi.", ra.getFlashAttributes().get("error"));
        verify(repo, never()).save(Mockito.any(Project.class));
    }

    @Test
    void createDefaultsStatusWhenMissingOrBlank() {
        Project noStatus = project("Logo", 1, null);
        assertEquals("redirect:/projects", controller.create(noStatus, ra));
        assertEquals("AKTIF", noStatus.getStatus());

        Project blankStatus = project("Web", 1, " ");
        controller.create(blankStatus, ra);
        assertEquals("AKTIF", blankStatus.getStatus());
        assertEquals("Proyek berhasil ditambahkan.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void createKeepsExplicitStatus() {
        Project p = project("Logo", 1, "SELESAI");
        controller.create(p, ra);
        assertEquals("SELESAI", p.getStatus());
        verify(repo).save(p);
    }

    @Test
    void editShowsExistingProject() {
        Project p = project("Logo", 1, "AKTIF");
        when(repo.findById(2)).thenReturn(Optional.of(p));
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("project-form", controller.edit(2, model, ra));
        assertEquals(p, model.getAttribute("project"));
        assertEquals("/projects/2", model.getAttribute("formAction"));
    }

    @Test
    void editRedirectsWhenMissing() {
        when(repo.findById(2)).thenReturn(Optional.empty());
        assertEquals("redirect:/projects", controller.edit(2, new ExtendedModelMap(), ra));
        assertEquals("Proyek tidak ditemukan.", ra.getFlashAttributes().get("error"));
    }

    @Test
    void updateRejectsInvalidInput() {
        assertEquals("redirect:/projects/2/edit", controller.update(2, project(null, 1, "AKTIF"), ra));
        assertEquals("redirect:/projects/2/edit", controller.update(2, project(" ", 1, "AKTIF"), ra));
        assertEquals("redirect:/projects/2/edit", controller.update(2, project("Logo", null, "AKTIF"), ra));
        verify(repo, never()).save(Mockito.any(Project.class));
    }

    @Test
    void updateSavesWithPathId() {
        Project p = project("Logo", 1, "AKTIF");
        assertEquals("redirect:/projects", controller.update(2, p, ra));
        assertEquals(2, p.getId());
        verify(repo).save(p);
        assertEquals("Proyek berhasil diperbarui.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void deleteRemovesProject() {
        assertEquals("redirect:/projects", controller.delete(2, ra));
        verify(repo).delete(2);
        assertEquals("Proyek dihapus.", ra.getFlashAttributes().get("success"));
    }
}
