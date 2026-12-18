package com.freelanceflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    private static AppConfig newConfig(String db, String user, String password) {
        JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:" + db + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", ""));
        AppConfig config = new AppConfig(jdbc);
        ReflectionTestUtils.setField(config, "adminUsername", user);
        ReflectionTestUtils.setField(config, "adminPassword", password);
        ReflectionTestUtils.setField(config, "adminFullname", "Super Admin");
        return config;
    }

    private static JdbcTemplate jdbcOf(AppConfig config) {
        return (JdbcTemplate) ReflectionTestUtils.getField(config, "jdbc");
    }

    @Test
    void initCreatesSchemaAndSeedsAdminOnce() {
        AppConfig config = newConfig("appconfig_seed", "boss", "rahasia");
        config.init();
        config.init(); // idempoten: admin tidak dibuat dua kali

        JdbcTemplate jdbc = jdbcOf(config);
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
        String hash = jdbc.queryForObject("SELECT password_hash FROM users WHERE username = ?", String.class, "boss");
        assertNotNull(hash);
        PasswordEncoder encoder = config.passwordEncoder();
        assertTrue(encoder.matches("rahasia", hash));
        for (String table : new String[]{"clients", "projects", "invoices", "invoice_items", "payments",
                "brief_analyses", "reminders"}) {
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class), table);
        }
    }
}
