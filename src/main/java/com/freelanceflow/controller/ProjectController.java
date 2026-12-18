package com.freelanceflow.controller;

import com.freelanceflow.model.Project;
import com.freelanceflow.repository.ClientRepository;
import com.freelanceflow.repository.ProjectRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/projects")
public class ProjectController {
    private static final String ATTR_PAGE_TITLE = "pageTitle";
    private static final String ATTR_ACTIVE_PAGE = "activePage";
    private static final String ATTR_PROJECTS = "projects";
    private static final String ATTR_ERROR = "error";
    private static final String ATTR_SUCCESS = "success";
    private static final String REDIRECT_PROJECTS = "redirect:/projects";

    private final ProjectRepository repo;
    private final ClientRepository clientRepo;

    public ProjectController(ProjectRepository repo, ClientRepository clientRepo) {
        this.repo = repo;
        this.clientRepo = clientRepo;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String status,
                       Model model) {
        model.addAttribute(ATTR_PAGE_TITLE, "Proyek");
        model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_PROJECTS);
        model.addAttribute(ATTR_PROJECTS, repo.findAll(q, status));
        model.addAttribute("q", q);
        model.addAttribute("status", status == null ? "SEMUA" : status);
        return ATTR_PROJECTS;
    }

    @GetMapping("/new")
    public String form(Model model) {
        model.addAttribute(ATTR_PAGE_TITLE, "Tambah Proyek");
        model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_PROJECTS);
        model.addAttribute("project", new Project());
        model.addAttribute("clients", clientRepo.findAll(null));
        model.addAttribute("formAction", "/projects");
        return "project-form";
    }

    @PostMapping
    public String create(@ModelAttribute Project project, RedirectAttributes ra) {
        if (project.getName() == null || project.getName().isBlank() || project.getClientId() == null) {
            ra.addFlashAttribute(ATTR_ERROR, "Nama proyek dan klien wajib diisi.");
            return "redirect:/projects/new";
        }
        if (project.getStatus() == null || project.getStatus().isBlank()) project.setStatus("AKTIF");
        repo.save(project);
        ra.addFlashAttribute(ATTR_SUCCESS, "Proyek berhasil ditambahkan.");
        return REDIRECT_PROJECTS;
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable int id, Model model, RedirectAttributes ra) {
        return repo.findById(id).map(p -> {
            model.addAttribute(ATTR_PAGE_TITLE, "Edit Proyek");
            model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_PROJECTS);
            model.addAttribute("project", p);
            model.addAttribute("clients", clientRepo.findAll(null));
            model.addAttribute("formAction", "/projects/" + id);
            return "project-form";
        }).orElseGet(() -> {
            ra.addFlashAttribute(ATTR_ERROR, "Proyek tidak ditemukan.");
            return REDIRECT_PROJECTS;
        });
    }

    @PostMapping("/{id}")
    public String update(@PathVariable int id, @ModelAttribute Project project, RedirectAttributes ra) {
        project.setId(id);
        if (project.getName() == null || project.getName().isBlank() || project.getClientId() == null) {
            ra.addFlashAttribute(ATTR_ERROR, "Nama proyek dan klien wajib diisi.");
            return "redirect:/projects/" + id + "/edit";
        }
        repo.save(project);
        ra.addFlashAttribute(ATTR_SUCCESS, "Proyek berhasil diperbarui.");
        return REDIRECT_PROJECTS;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes ra) {
        repo.delete(id);
        ra.addFlashAttribute(ATTR_SUCCESS, "Proyek dihapus.");
        return REDIRECT_PROJECTS;
    }
}
