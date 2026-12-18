package com.freelanceflow.repository;

import com.freelanceflow.model.Project;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class ProjectRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Project> mapper = (rs, rn) -> {
        Project p = new Project();
        p.setId(rs.getInt("id"));
        p.setClientId(rs.getInt("client_id"));
        p.setClientName(rs.getString("client_name"));
        p.setName(rs.getString("name"));
        p.setBrief(rs.getString("brief"));
        p.setStatus(rs.getString("status"));
        p.setFeeTotal(rs.getBigDecimal("fee_total"));
        p.setStartDate(rs.getObject("start_date", LocalDate.class));
        p.setDueDate(rs.getObject("due_date", LocalDate.class));
        p.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return p;
    };

    public ProjectRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static final String BASE = "SELECT p.*, c.name AS client_name FROM projects p JOIN clients c ON c.id=p.client_id ";

    public List<Project> findAll(String q, String status) {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE 1=1 ");
        List<Object> args = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            sql.append("AND (LOWER(p.name) LIKE ? OR LOWER(c.name) LIKE ?) ");
            String like = "%" + q.toLowerCase() + "%";
            args.add(like); args.add(like);
        }
        if (status != null && !status.isBlank() && !"SEMUA".equals(status)) {
            sql.append("AND p.status = ? ");
            args.add(status);
        }
        sql.append("ORDER BY p.created_at DESC");
        return jdbc.query(sql.toString(), mapper, args.toArray());
    }

    public List<Project> findByClient(int clientId) {
        return jdbc.query(BASE + "WHERE p.client_id = ? ORDER BY p.created_at DESC", mapper, clientId);
    }

    public Optional<Project> findById(int id) {
        List<Project> list = jdbc.query(BASE + "WHERE p.id = ?", mapper, id);
        return list.stream().findFirst();
    }

    public int count() {
        return Objects.requireNonNullElse(jdbc.queryForObject("SELECT COUNT(*) FROM projects", Integer.class), 0);
    }

    public int countActive() {
        return Objects.requireNonNullElse(
                jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE status='AKTIF'", Integer.class), 0);
    }

    public Project save(Project p) {
        // fee_total NOT NULL: form kosong => 0
        BigDecimal fee = Objects.requireNonNullElse(p.getFeeTotal(), BigDecimal.ZERO);
        p.setFeeTotal(fee);
        if (p.getId() == null) {
            KeyHolder kh = new GeneratedKeyHolder();
            jdbc.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO projects (client_id, name, brief, status, fee_total, start_date, due_date) VALUES (?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS);
                ps.setInt(1, p.getClientId());
                ps.setString(2, p.getName());
                ps.setString(3, p.getBrief());
                ps.setString(4, p.getStatus() == null ? "AKTIF" : p.getStatus());
                ps.setBigDecimal(5, fee);
                ps.setObject(6, p.getStartDate());
                ps.setObject(7, p.getDueDate());
                return ps;
            }, kh);
            p.setId(((Number) kh.getKeys().get("id")).intValue());
            return p;
        } else {
            jdbc.update("UPDATE projects SET client_id=?, name=?, brief=?, status=?, fee_total=?, start_date=?, due_date=? WHERE id=?",
                    p.getClientId(), p.getName(), p.getBrief(), p.getStatus(), fee, p.getStartDate(), p.getDueDate(), p.getId());
            return p;
        }
    }

    public void delete(int id) { jdbc.update("DELETE FROM projects WHERE id=?", id); }
}
