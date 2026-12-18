package com.freelanceflow.repository;

import com.freelanceflow.model.Project;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class ProjectRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Project> mapper = (rs, rn) -> {
        Project p = new Project();
        p.setId(rs.getInt("id"));
        p.setClientId(rs.getInt("client_id"));
        try { p.setClientName(rs.getString("client_name")); } catch (Exception ignored) {}
        p.setName(rs.getString("name"));
        p.setBrief(rs.getString("brief"));
        p.setStatus(rs.getString("status"));
        p.setFeeTotal(rs.getBigDecimal("fee_total"));
        Date sd = rs.getDate("start_date");
        Date dd = rs.getDate("due_date");
        p.setStartDate(sd != null ? sd.toLocalDate() : null);
        p.setDueDate(dd != null ? dd.toLocalDate() : null);
        p.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return p;
    };

    public ProjectRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static final String BASE = "SELECT p.*, c.name AS client_name FROM projects p JOIN clients c ON c.id=p.client_id ";

    public List<Project> findAll(String q, String status) {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE 1=1 ");
        java.util.ArrayList<Object> args = new java.util.ArrayList<>();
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
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM projects", Integer.class);
        return n == null ? 0 : n;
    }

    public int countActive() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE status='AKTIF'", Integer.class);
        return n == null ? 0 : n;
    }

    public Project save(Project p) {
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
                ps.setBigDecimal(5, p.getFeeTotal());
                ps.setObject(6, p.getStartDate());
                ps.setObject(7, p.getDueDate());
                return ps;
            }, kh);
            p.setId(((Number) kh.getKeys().get("id")).intValue());
            return p;
        } else {
            jdbc.update("UPDATE projects SET client_id=?, name=?, brief=?, status=?, fee_total=?, start_date=?, due_date=? WHERE id=?",
                    p.getClientId(), p.getName(), p.getBrief(), p.getStatus(), p.getFeeTotal(), p.getStartDate(), p.getDueDate(), p.getId());
            return p;
        }
    }

    public void delete(int id) { jdbc.update("DELETE FROM projects WHERE id=?", id); }
}
