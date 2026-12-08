package org.delcom.ifs25004springbootfreelanceflow.adapter.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Identifiable;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IRepository;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Map;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/** Akses data JDBC murni (PreparedStatement, tanpa ORM). */
public abstract class AbstractJdbcRepository<T extends Identifiable<T>> implements IRepository<T, Integer> {
    private final JdbcTemplate jdbc;
    private final String table;
    private final String[] columns;
    private final RowMapper<T> mapper;

    protected AbstractJdbcRepository(JdbcTemplate jdbc, String table, String[] columns, RowMapper<T> mapper) {
        this.jdbc = jdbc;
        this.table = table;
        this.columns = columns;
        this.mapper = mapper;
    }

    /** Nilai kolom, urutannya sama dengan {@code columns}. */
    protected abstract Object[] values(T entity);

    @Override public T save(T entity) {
        Object[] values = values(entity);
        if (entity.id() == null) {
            String sql = "INSERT INTO " + table + " (" + String.join(",", columns) + ") VALUES ("
                    + "?,".repeat(columns.length - 1) + "?)";
            KeyHolder keys = new GeneratedKeyHolder();
            jdbc.update(con -> {
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
                return ps;
            }, keys);
            Number id = (Number) Objects.requireNonNull(keys.getKeys()).entrySet().stream()
                    .filter(e -> e.getKey().equalsIgnoreCase("id")).map(Map.Entry::getValue).findFirst().orElseThrow();
            return entity.withId(id.intValue());
        }
        String set = Arrays.stream(columns).map(c -> c + "=?").collect(Collectors.joining(","));
        Object[] args = Arrays.copyOf(values, values.length + 1);
        args[values.length] = entity.id();
        jdbc.update("UPDATE " + table + " SET " + set + " WHERE id=?", args);
        return entity;
    }

    @Override public Optional<T> findById(Integer id) {
        return jdbc.query("SELECT * FROM " + table + " WHERE id=?", mapper, id).stream().findFirst();
    }

    @Override public List<T> findAll() {
        return jdbc.query("SELECT * FROM " + table + " ORDER BY id DESC", mapper);
    }

    @Override public void deleteById(Integer id) {
        jdbc.update("DELETE FROM " + table + " WHERE id=?", id);
    }
}
