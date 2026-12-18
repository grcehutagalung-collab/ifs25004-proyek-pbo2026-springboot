package com.freelanceflow.repository;

import com.freelanceflow.model.Payment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Repository
public class PaymentRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Payment> mapper = (rs, rn) -> {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        p.setInvoiceId(rs.getInt("invoice_id"));
        try { p.setInvoiceNumber(rs.getString("invoice_number")); } catch (Exception ignored) {}
        p.setAmount(rs.getBigDecimal("amount"));
        p.setPaidAt(rs.getDate("paid_at").toLocalDate());
        p.setMethod(rs.getString("method"));
        p.setNote(rs.getString("note"));
        p.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return p;
    };

    public PaymentRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Payment> findByInvoice(int invoiceId) {
        return jdbc.query("SELECT p.*, i.invoice_number FROM payments p JOIN invoices i ON i.id=p.invoice_id WHERE p.invoice_id=? ORDER BY p.paid_at DESC, p.id DESC",
                mapper, invoiceId);
    }

    public List<Payment> findRecent(int limit) {
        return jdbc.query("SELECT p.*, i.invoice_number FROM payments p JOIN invoices i ON i.id=p.invoice_id ORDER BY p.paid_at DESC, p.id DESC LIMIT ?",
                mapper, limit);
    }

    public java.math.BigDecimal sumForInvoice(int invoiceId) {
        java.math.BigDecimal v = jdbc.queryForObject("SELECT COALESCE(SUM(amount),0) FROM payments WHERE invoice_id=?", java.math.BigDecimal.class, invoiceId);
        return v == null ? java.math.BigDecimal.ZERO : v;
    }

    public Payment save(Payment p) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO payments (invoice_id, amount, paid_at, method, note) VALUES (?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, p.getInvoiceId());
            ps.setBigDecimal(2, p.getAmount());
            ps.setObject(3, p.getPaidAt());
            ps.setString(4, p.getMethod());
            ps.setString(5, p.getNote());
            return ps;
        }, kh);
        p.setId(((Number) kh.getKeys().get("id")).intValue());
        return p;
    }

    public void delete(int id) { jdbc.update("DELETE FROM payments WHERE id=?", id); }
}
