package com.freelanceflow.controller;

import com.freelanceflow.model.Client;
import com.freelanceflow.model.Project;
import com.freelanceflow.repository.ClientRepository;
import com.freelanceflow.repository.ProjectRepository;
import com.freelanceflow.service.AiBriefService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BriefControllerTest {
    private AiBriefService ai;
    private ProjectRepository projectRepo;
    private ClientRepository clientRepo;
    private BriefController controller;
    private final List<Project> projects = List.of(new Project());
    private final List<Client> clients = List.of(new Client());

    @BeforeEach
    void setUp() {
        ai = Mockito.mock(AiBriefService.class);
        projectRepo = Mockito.mock(ProjectRepository.class);
        clientRepo = Mockito.mock(ClientRepository.class);
        controller = new BriefController(ai, projectRepo, clientRepo);
        when(projectRepo.findAll(null, null)).thenReturn(projects);
        when(clientRepo.findAll(null)).thenReturn(clients);
    }

    @Test
    void pageWithoutProject() {
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("brief", controller.page(null, model));
        assertEquals(projects, model.getAttribute("projects"));
        assertEquals(clients, model.getAttribute("clients"));
        assertFalse(model.containsAttribute("prefillBrief"));
    }

    @Test
    void pagePrefillsBriefOfSelectedProject() {
        Project p = new Project();
        p.setBrief("isi brief");
        when(projectRepo.findById(4)).thenReturn(Optional.of(p));
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("brief", controller.page(4, model));
        assertEquals("isi brief", model.getAttribute("prefillBrief"));
        assertEquals(4, model.getAttribute("selectedProjectId"));
    }

    @Test
    void pageIgnoresUnknownProject() {
        when(projectRepo.findById(4)).thenReturn(Optional.empty());
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("brief", controller.page(4, model));
        assertFalse(model.containsAttribute("prefillBrief"));
    }

    @Test
    void analyzeRejectsNullAndBlankBrief() {
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("brief", controller.analyze(null, null, model));
        assertEquals("Tempelkan brief proyek terlebih dahulu.", model.getAttribute("error"));

        ExtendedModelMap model2 = new ExtendedModelMap();
        assertEquals("brief", controller.analyze("   ", 1, model2));
        assertEquals("Tempelkan brief proyek terlebih dahulu.", model2.getAttribute("error"));
        verify(ai, never()).analyze(Mockito.anyString());
    }

    @Test
    void analyzeShowsAiResult() {
        Map<String, Object> result = Map.of("ringkasan", "ok");
        when(ai.analyze("Buat logo")).thenReturn(result);
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("brief", controller.analyze("Buat logo", 2, model));
        assertEquals(result, model.getAttribute("result"));
        assertEquals("Buat logo", model.getAttribute("briefInput"));
        assertNull(model.getAttribute("error"));
    }

    @Test
    void saveToProjectUpdatesBrief() {
        Project p = new Project();
        when(projectRepo.findById(4)).thenReturn(Optional.of(p));
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/projects/4/edit", controller.saveToProject(4, "brief baru", ra));
        assertEquals("brief baru", p.getBrief());
        verify(projectRepo).save(p);
        assertEquals("Brief disimpan ke proyek.", ra.getFlashAttributes().get("success"));
    }

    @Test
    void saveToProjectReportsMissingProject() {
        when(projectRepo.findById(4)).thenReturn(Optional.empty());
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        assertEquals("redirect:/brief", controller.saveToProject(4, "x", ra));
        assertEquals("Proyek tidak ditemukan.", ra.getFlashAttributes().get("error"));
    }
}
