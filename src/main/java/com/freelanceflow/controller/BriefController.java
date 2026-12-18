package com.freelanceflow.controller;

import com.freelanceflow.model.Project;
import com.freelanceflow.repository.ClientRepository;
import com.freelanceflow.repository.ProjectRepository;
import com.freelanceflow.service.AiBriefService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
@RequestMapping("/brief")
public class BriefController {
    private static final String ATTR_BRIEF = "brief";

    private final AiBriefService aiService;
    private final ProjectRepository projectRepo;
    private final ClientRepository clientRepo;

    public BriefController(AiBriefService aiService, ProjectRepository projectRepo, ClientRepository clientRepo) {
        this.aiService = aiService;
        this.projectRepo = projectRepo;
        this.clientRepo = clientRepo;
    }

    @GetMapping
    public String page(@RequestParam(required = false) Integer projectId, Model model) {
        model.addAttribute("pageTitle", "AI Pemecah Brief");
        model.addAttribute("activePage", ATTR_BRIEF);
        model.addAttribute("projects", projectRepo.findAll(null, null));
        model.addAttribute("clients", clientRepo.findAll(null));
        model.addAttribute("selectedProjectId", projectId);
        if (projectId != null) {
            projectRepo.findById(projectId).ifPresent(p -> model.addAttribute("prefillBrief", p.getBrief()));
        }
        return ATTR_BRIEF;
    }

    @PostMapping("/analyze")
    public String analyze(@RequestParam String brief,
                          @RequestParam(required = false) Integer projectId,
                          Model model) {
        model.addAttribute("pageTitle", "AI Pemecah Brief");
        model.addAttribute("activePage", ATTR_BRIEF);
        model.addAttribute("projects", projectRepo.findAll(null, null));
        model.addAttribute("clients", clientRepo.findAll(null));
        model.addAttribute("briefInput", brief);
        model.addAttribute("selectedProjectId", projectId);
        if (brief == null || brief.isBlank()) {
            model.addAttribute("error", "Tempelkan brief proyek terlebih dahulu.");
            return ATTR_BRIEF;
        }
        Map<String, Object> result = aiService.analyze(brief);
        model.addAttribute("result", result);
        return ATTR_BRIEF;
    }

    @PostMapping("/save-to-project")
    public String saveToProject(@RequestParam Integer projectId,
                                @RequestParam String brief,
                                RedirectAttributes ra) {
        return projectRepo.findById(projectId).map(p -> {
            p.setBrief(brief);
            projectRepo.save(p);
            ra.addFlashAttribute("success", "Brief disimpan ke proyek.");
            return "redirect:/projects/" + projectId + "/edit";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "Proyek tidak ditemukan.");
            return "redirect:/brief";
        });
    }
}
