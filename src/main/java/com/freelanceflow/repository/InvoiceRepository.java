package com.freelanceflow.repository;

import com.freelanceflow.model.Invoice;
import com.freelanceflow.model.InvoiceItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class InvoiceRepository {
    private final JdbcTemplate jdbc;

    private final RowMapper<Invoice> mapper = (rs, rn) -> {
        Invoice i = new Invoice();
        i.setId(rs.getInt("id"));
        i.setInvoiceNumber(rs.getString("invoice_number"));
        i.setClientId(rs.getInt("client_id"));
        try { i.setClientName(rs.getString("client_name")); } catch (Exception ignored) {}
        int pid = rs.getInt("project_id");
        i.setProjectId(rs.wasNull() ? null : pid);
        try { i.setProjectName(rs.getString("project_name")); } catch (Exception ignored) {}
        Date idate = rs.getDate("issue_date");
        Date ddate = rs.getDate("due_date");
        i.setIssueDate(idate != null ? idate.toLocalDate() : null);
        i.setDueDate(ddate != null ? ddate.toLocalDate() : null);
        i.setStatus(rs.getString("status"));
        i.setSubtotal(rs.getBigDecimal("subtotal"));
        i.setTaxPercent(rs.getBigDecimal("tax_percent"));
        i.setDiscount(rs.getBigDecimal("discount"));
        i.setTotal(rs.getBigDecimal("total"));
        i.setAmountPaid(rs.getBigDecimal("amount_paid"));
        i.setNotes(rs.getString("notes"));
        i.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return i;
    };

    private final RowMapper<InvoiceItem> itemMapper = (rs, rn) -> {
        InvoiceItem it = new InvoiceItem();
        it.setId(rs.getInt("id"));
        it.setInvoiceId(rs.getInt("invoice_id"));
        it.setDescription(rs.getString("description"));
        it.setQuantity(rs.getBigDecimal("quantity"));
        it.setUnitPrice(rs.getBigDecimal("unit_price"));
        it.setLineTotal(rs.getBigDecimal("line_total"));
        return it;
    };

    public InvoiceRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static final String BASE = "SELECT i.*, c.name AS client_name, p.name AS project_name " +
            "FROM invoices i JOIN clients c ON c.id=i.client_id " +
            "LEFT JOIN projects p ON p.id=i.project_id ";

    public List<Invoice> findAll(String q, String status) {
        StringBuilder sql = new StringBuilder(BASE).append("WHERE 1=1 ");
        java.util.ArrayList<Object> args = new java.util.ArrayList<>();
        if (q != null && !q.isBlank()) {
            sql.append("AND (LOWER(i.invoice_number) LIKE ? OR LOWER(c.name) LIKE ?) ");
            String like = "%" + q.toLowerCase() + "%";
            args.add(like); args.add(like);
        }
        if (status != null && !status.isBlank() && !"SEMUA".equals(status)) {
            if ("JATUH_TEMPO".equals(status)) {
                sql.append("AND i.due_date < CURRENT_DATE AND i.status NOT IN ('LUNAS','DRAFT') ");
            } else {
                sql.append("AND i.status = ? ");
                args.add(status);
            }
        }
        sql.append("ORDER BY i.created_at DESC");
        return jdbc.query(sql.toString(), mapper, args.toArray());
    }

    public Optional<Invoice> findById(int id) {
        List<Invoice> list = jdbc.query(BASE + "WHERE i.id = ?", mapper, id);
        return list.stream().findFirst();
    }

    public List<InvoiceItem> findItems(int invoiceId) {
        return jdbc.query("SELECT * FROM invoice_items WHERE invoice_id=? ORDER BY id", itemMapper, invoiceId);
    }

    public int count() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM invoices", Integer.class);
        return n == null ? 0 : n;
    }

    public int countByStatus(String status) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM invoices WHERE status=?", Integer.class, status);
        return n == null ? 0 : n;
    }

    public int countOverdue() {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM invoices WHERE due_date < CURRENT_DATE AND status NOT IN ('LUNAS','DRAFT')",
                Integer.class);
        return n == null ? 0 : n;
    }

    public BigDecimal sumTotal() {
        BigDecimal v = jdbc.queryForObject("SELECT COALESCE(SUM(total),0) FROM invoices WHERE status <> 'DRAFT'", BigDecimal.class);
        return v == null ? BigDecimal.ZERO : v;
    }

    public BigDecimal sumPaid() {
        BigDecimal v = jdbc.queryForObject("SELECT COALESCE(SUM(amount_paid),0) FROM invoices WHERE status <> 'DRAFT'", BigDecimal.class);
        return v == null ? BigDecimal.ZERO : v;
    }

    public BigDecimal sumOutstanding() {
        BigDecimal v = jdbc.queryForObject(
                "SELECT COALESCE(SUM(total - amount_paid),0) FROM invoices WHERE status NOT IN ('LUNAS','DRAFT')", BigDecimal.class);
        return v == null ? BigDecimal.ZERO : v;
    }

    public BigDecimal sumOverdueAmount() {
        BigDecimal v = jdbc.queryForObject(
                "SELECT COALESCE(SUM(total - amount_paid),0) FROM invoices WHERE due_date < CURRENT_DATE AND status NOT IN ('LUNAS','DRAFT')", BigDecimal.class);
        return v == null ? BigDecimal.ZERO : v;
    }

    public String nextInvoiceNumber() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) + 1 FROM invoices", Integer.class);
        int seq = n == null ? 1 : n;
        String year = String.valueOf(java.time.LocalDate.now().getYear());
        return String.format("INV-%s-%04d", year, seq);
    }

    public Invoice save(Invoice inv) {
        if (inv.getId() == null) {
            KeyHolder kh = new GeneratedKeyHolder();
            jdbc.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO invoices (invoice_number, client_id, project_id, issue_date, due_date, status, subtotal, tax_percent, discount, total, amount_paid, notes) " +
                                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, inv.getInvoiceNumber());
                ps.setInt(2, inv.getClientId());
                if (inv.getProjectId() == null) ps.setNull(3, java.sql.Types.INTEGER); else ps.setInt(3, inv.getProjectId());
                ps.setObject(4, inv.getIssueDate());
                ps.setObject(5, inv.getDueDate());
                ps.setString(6, inv.getStatus());
                ps.setBigDecimal(7, inv.getSubtotal());
                ps.setBigDecimal(8, inv.getTaxPercent());
                ps.setBigDecimal(9, inv.getDiscount());
                ps.setBigDecimal(10, inv.getTotal());
                ps.setBigDecimal(11, inv.getAmountPaid());
                ps.setString(12, inv.getNotes());
                return ps;
            }, kh);
            inv.setId(((Number) kh.getKeys().get("id")).intValue());
        } else {
            jdbc.update("UPDATE invoices SET client_id=?, project_id=?, issue_date=?, due_date=?, status=?, subtotal=?, tax_percent=?, discount=?, total=?, amount_paid=?, notes=? WHERE id=?",
                    inv.getClientId(), inv.getProjectId(), inv.getIssueDate(), inv.getDueDate(), inv.getStatus(),
                    inv.getSubtotal(), inv.getTaxPercent(), inv.getDiscount(), inv.getTotal(), inv.getAmountPaid(), inv.getNotes(), inv.getId());
        }
        return inv;
    }

    public void replaceItems(int invoiceId, List<InvoiceItem> items) {
        jdbc.update("DELETE FROM invoice_items WHERE invoice_id=?", invoiceId);
        for (InvoiceItem it : items) {
            jdbc.update("INSERT INTO invoice_items (invoice_id, description, quantity, unit_price, line_total) VALUES (?,?,?,?,?)",
                    invoiceId, it.getDescription(), it.getQuantity(), it.getUnitPrice(), it.getLineTotal());
        }
    }

    public void updatePaymentStatus(int invoiceId, BigDecimal amountPaid, String status) {
        jdbc.update("UPDATE invoices SET amount_paid=?, status=? WHERE id=?", amountPaid, status, invoiceId);
    }

    public void delete(int id) { jdbc.update("DELETE FROM invoices WHERE id=?", id); }

    public List<Invoice> findOverdue() {
        return jdbc.query(BASE + "WHERE i.due_date < CURRENT_DATE AND i.status NOT IN ('LUNAS','DRAFT') ORDER BY i.due_date ASC", mapper);
    }
}
