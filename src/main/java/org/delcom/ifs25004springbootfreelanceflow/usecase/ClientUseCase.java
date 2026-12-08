package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Client;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IClientRepository;
import java.util.List;
import java.util.Locale;

public class ClientUseCase {
    private final IClientRepository clients;

    public ClientUseCase(IClientRepository clients) { this.clients = clients; }

    public Client create(Integer userId, String name, String contact, String organization) {
        return clients.save(new Client(null, Validator.required(userId, "Pengguna"),
                Validator.notBlank(name, "Nama klien"), contact, organization));
    }

    public Client update(Integer id, String name, String contact, String organization) {
        Client c = get(id);
        return clients.save(new Client(c.id(), c.userId(), Validator.notBlank(name, "Nama klien"), contact, organization));
    }

    public void delete(Integer id) {
        get(id);
        clients.deleteById(id);
    }

    public Client get(Integer id) {
        return clients.findById(id).orElseThrow(() -> new EntityNotFoundException("Klien", id));
    }

    /** Daftar klien milik pengguna, terbaru di atas, dengan pencarian nama/instansi (boleh kosong). */
    public List<Client> list(Integer userId, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return clients.findByUserId(userId).stream()
                .filter(c -> c.name().toLowerCase(Locale.ROOT).contains(q)
                        || (c.organization() != null && c.organization().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
    }
}
