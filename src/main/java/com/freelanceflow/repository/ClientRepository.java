package com.freelanceflow.repository;

import com.freelanceflow.model.Client;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class ClientRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Client> mapper = (rs, rn) -> {
        Client c = new Client();
        c.setId(rs.getInt("id"));
        c.setName(rs.getString("name"));
        c.setCompany(rs.getString("company"));
        c.setEmail(rs.getString("email"));
        c.setPhone(rs.getString("phone"));
        c.setAddress(rs.getString("address"));
        c.setNotes(rs.getString("notes"));
        c.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return c;
    };

    public ClientRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Client> findAll(String q) {
        if (q != null && !q.isBlank()) {
            String like = "%" + q.toLowerCase() + "%";
            return jdbc.query("SELECT * FROM clients WHERE LOWER(name) LIKE ? OR LOWER(COALESCE(company,'')) LIKE ? OR LOWER(COALESCE(email,'')) LIKE ? ORDER BY created_at DESC",
                    mapper, like, like, like);
        }
        return jdbc.query("SELECT * FROM clients ORDER BY created_at DESC", mapper);
    }

    public Optional<Client> findById(int id) {
        List<Client> list = jdbc.query("SELECT * FROM clients WHERE id = ?", mapper, id);
        return list.stream().findFirst();
    }

    public int count() {
        return Objects.requireNonNullElse(jdbc.queryForObject("SELECT COUNT(*) FROM clients", Integer.class), 0);
    }

    public Client save(Client c) {
        if (c.getId() == null) {
            KeyHolder kh = new GeneratedKeyHolder();
            jdbc.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO clients (name, company, email, phone, address, notes) VALUES (?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, c.getName());
                ps.setString(2, c.getCompany());
                ps.setString(3, c.getEmail());
                ps.setString(4, c.getPhone());
                ps.setString(5, c.getAddress());
                ps.setString(6, c.getNotes());
                return ps;
            }, kh);
            c.setId(((Number) kh.getKeys().get("id")).intValue());
            return c;
        } else {
            jdbc.update("UPDATE clients SET name=?, company=?, email=?, phone=?, address=?, notes=? WHERE id=?",
                    c.getName(), c.getCompany(), c.getEmail(), c.getPhone(), c.getAddress(), c.getNotes(), c.getId());
            return c;
        }
    }

    public void delete(int id) {
        jdbc.update("DELETE FROM clients WHERE id = ?", id);
    }
}
