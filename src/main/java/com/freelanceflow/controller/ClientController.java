package com.freelanceflow.controller;

import com.freelanceflow.model.Client;
import com.freelanceflow.repository.ClientRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/clients")
public class ClientController {
    private final ClientRepository repo;

    public ClientController(ClientRepository repo) { this.repo = repo; }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("pageTitle", "Klien");
        model.addAttribute("activePage", "clients");
        model.addAttribute("clients", repo.findAll(q));
        model.addAttribute("q", q);
        return "clients";
    }

    @GetMapping("/new")
    public String form(Model model) {
        model.addAttribute("pageTitle", "Tambah Klien");
        model.addAttribute("activePage", "clients");
        model.addAttribute("client", new Client());
        model.addAttribute("formAction", "/clients");
        return "client-form";
    }

    @PostMapping
    public String create(@ModelAttribute Client client, RedirectAttributes ra) {
        if (client.getName() == null || client.getName().isBlank()) {
            ra.addFlashAttribute("error", "Nama klien wajib diisi.");
            return "redirect:/clients/new";
        }
        repo.save(client);
        ra.addFlashAttribute("success", "Klien berhasil ditambahkan.");
        return "redirect:/clients";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable int id, Model model, RedirectAttributes ra) {
        return repo.findById(id).map(c -> {
            model.addAttribute("pageTitle", "Edit Klien");
            model.addAttribute("activePage", "clients");
            model.addAttribute("client", c);
            model.addAttribute("formAction", "/clients/" + id);
            return "client-form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("error", "Klien tidak ditemukan.");
            return "redirect:/clients";
        });
    }

    @PostMapping("/{id}")
    public String update(@PathVariable int id, @ModelAttribute Client client, RedirectAttributes ra) {
        client.setId(id);
        if (client.getName() == null || client.getName().isBlank()) {
            ra.addFlashAttribute("error", "Nama klien wajib diisi.");
            return "redirect:/clients/" + id + "/edit";
        }
        repo.save(client);
        ra.addFlashAttribute("success", "Klien berhasil diperbarui.");
        return "redirect:/clients";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes ra) {
        try {
            repo.delete(id);
            ra.addFlashAttribute("success", "Klien dihapus.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Klien tidak bisa dihapus karena masih memiliki data terkait.");
        }
        return "redirect:/clients";
    }
}
