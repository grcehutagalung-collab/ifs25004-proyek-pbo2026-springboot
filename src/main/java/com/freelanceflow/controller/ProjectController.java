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
        model.addAttribute("pageTitle", "Proyek");
        model.addAttribute("activePage", "projects");
        model.addAttribute("projects", repo.findAll(q, status));
        model.addAttribute("q", q);
        model.addAttribute("status", status == null ? "SEMUA" : status);
        return "projects";
    }

    @GetMapping("/new")
    public String form(Model model) {
        model.addAttribute("pageTitle", "Tambah Proyek");
        model.addAttribute("activePage", "projects");
        model.addAttribute("project", new Project());
        model.addAttribute("clients", clientRepo.findAll(null));
        model.addAttribute("formAction", "/projects");
        return "project-form";
    }

    @PostMapping
    public String create(@ModelAttribute Project project, RedirectAttributes ra) {
        if (project.getName() == null || project.getName().isBlank() || project.getClientId() == null) {
            ra.addFlashAttribute("error", "Nama proyek dan klien wajib diisi.");
            return "redirect:/projects/new";
        }
        if (project.getStatus() == null || project.getStatus().isBlank()) project.setStatus("AKTIF");
        repo.save(project);
        ra.addFlashAttribute("success", "Proyek berhasil ditambahkan.");
        return "redirect:/projects";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable int id, Model model, RedirectAttributes ra) {
        return repo.findById(id).map(p -> {
            model.addAttribute("pageTitle", "Edit Proyek");
            model.addAttribute("activePage", "projects");
            model.addAttribute("project", p);
            model.addAttribute("clients", clientRepo.findAll(null));
            model.addAttribute("formAction", "/projects/" + id);
            return "project-form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "Proyek tidak ditemukan.");
            return "redirect:/projects";
        });
    }

    @PostMapping("/{id}")
    public String update(@PathVariable int id, @ModelAttribute Project project, RedirectAttributes ra) {
        project.setId(id);
        if (project.getName() == null || project.getName().isBlank() || project.getClientId() == null) {
            ra.addFlashAttribute("error", "Nama proyek dan klien wajib diisi.");
            return "redirect:/projects/" + id + "/edit";
        }
        repo.save(project);
        ra.addFlashAttribute("success", "Proyek berhasil diperbarui.");
        return "redirect:/projects";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes ra) {
        repo.delete(id);
        ra.addFlashAttribute("success", "Proyek dihapus.");
        return "redirect:/projects";
    }
}
