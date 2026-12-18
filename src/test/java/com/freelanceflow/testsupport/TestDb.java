package com.freelanceflow.testsupport;

import com.freelanceflow.config.AppConfig;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.atomic.AtomicInteger;

/** Membuat database H2 in-memory (mode PostgreSQL) baru lengkap dengan skema aplikasi. */
public final class TestDb {
    private static final AtomicInteger SEQ = new AtomicInteger();

    private TestDb() {
    }

    public static JdbcTemplate newJdbc() {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:freelanceflow" + SEQ.incrementAndGet() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTemplate jdbc = new JdbcTemplate(ds);
        AppConfig config = new AppConfig(jdbc);
        ReflectionTestUtils.setField(config, "adminUsername", "admin");
        ReflectionTestUtils.setField(config, "adminPassword", "admin123");
        ReflectionTestUtils.setField(config, "adminFullname", "Administrator");
        config.init();
        return jdbc;
    }
}
