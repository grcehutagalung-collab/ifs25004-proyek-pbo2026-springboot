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
    private static final String ATTR_PAGE_TITLE = "pageTitle";
    private static final String ATTR_ACTIVE_PAGE = "activePage";
    private static final String ATTR_CLIENTS = "clients";
    private static final String ATTR_ERROR = "error";
    private static final String ATTR_SUCCESS = "success";
    private static final String REDIRECT_CLIENTS = "redirect:/clients";

    private final ClientRepository repo;

    public ClientController(ClientRepository repo) { this.repo = repo; }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute(ATTR_PAGE_TITLE, "Klien");
        model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_CLIENTS);
        model.addAttribute(ATTR_CLIENTS, repo.findAll(q));
        model.addAttribute("q", q);
        return ATTR_CLIENTS;
    }

    @GetMapping("/new")
    public String form(Model model) {
        model.addAttribute(ATTR_PAGE_TITLE, "Tambah Klien");
        model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_CLIENTS);
        model.addAttribute("client", new Client());
        model.addAttribute("formAction", "/clients");
        return "client-form";
    }

    @PostMapping
    public String create(@ModelAttribute Client client, RedirectAttributes ra) {
        if (client.getName() == null || client.getName().isBlank()) {
            ra.addFlashAttribute(ATTR_ERROR, "Nama klien wajib diisi.");
            return "redirect:/clients/new";
        }
        repo.save(client);
        ra.addFlashAttribute(ATTR_SUCCESS, "Klien berhasil ditambahkan.");
        return REDIRECT_CLIENTS;
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable int id, Model model, RedirectAttributes ra) {
        return repo.findById(id).map(c -> {
            model.addAttribute(ATTR_PAGE_TITLE, "Edit Klien");
            model.addAttribute(ATTR_ACTIVE_PAGE, ATTR_CLIENTS);
            model.addAttribute("client", c);
            model.addAttribute("formAction", "/clients/" + id);
            return "client-form";
        }).orElseGet(() -> {
            ra.addFlashAttribute(ATTR_ERROR, "Klien tidak ditemukan.");
            return REDIRECT_CLIENTS;
        });
    }

    @PostMapping("/{id}")
    public String update(@PathVariable int id, @ModelAttribute Client client, RedirectAttributes ra) {
        client.setId(id);
        if (client.getName() == null || client.getName().isBlank()) {
            ra.addFlashAttribute(ATTR_ERROR, "Nama klien wajib diisi.");
            return "redirect:/clients/" + id + "/edit";
        }
        repo.save(client);
        ra.addFlashAttribute(ATTR_SUCCESS, "Klien berhasil diperbarui.");
        return REDIRECT_CLIENTS;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable int id, RedirectAttributes ra) {
        try {
            repo.delete(id);
            ra.addFlashAttribute(ATTR_SUCCESS, "Klien dihapus.");
        } catch (Exception e) {
            ra.addFlashAttribute(ATTR_ERROR, "Klien tidak bisa dihapus karena masih memiliki data terkait.");
        }
        return REDIRECT_CLIENTS;
    }
}
