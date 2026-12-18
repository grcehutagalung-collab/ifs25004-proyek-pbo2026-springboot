package com.freelanceflow.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import jakarta.annotation.PostConstruct;

import java.util.Objects;

@Configuration
public class AppConfig {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Value("${app.admin.username:admin}")
    private String adminUsername;
    @Value("${app.admin.password:admin123}")
    private String adminPassword;
    @Value("${app.admin.fullname:Administrator}")
    private String adminFullname;

    public AppConfig(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return passwordEncoder;
    }

    @PostConstruct
    public void init() {
        createTables();
        seedAdmin();
    }

    private void createTables() {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS users (
                id SERIAL PRIMARY KEY,
                username VARCHAR(100) NOT NULL UNIQUE,
                password_hash VARCHAR(255) NOT NULL,
                full_name VARCHAR(200) NOT NULL,
                role VARCHAR(20) NOT NULL DEFAULT 'ADMIN',
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS clients (
                id SERIAL PRIMARY KEY,
                name VARCHAR(200) NOT NULL,
                company VARCHAR(200),
                email VARCHAR(200),
                phone VARCHAR(50),
                address TEXT,
                notes TEXT,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS projects (
                id SERIAL PRIMARY KEY,
                client_id INTEGER NOT NULL REFERENCES clients(id) ON DELETE CASCADE,
                name VARCHAR(200) NOT NULL,
                brief TEXT,
                status VARCHAR(30) NOT NULL DEFAULT 'AKTIF',
                fee_total NUMERIC(14,2) NOT NULL DEFAULT 0,
                start_date DATE,
                due_date DATE,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS invoices (
                id SERIAL PRIMARY KEY,
                invoice_number VARCHAR(50) NOT NULL UNIQUE,
                client_id INTEGER NOT NULL REFERENCES clients(id) ON DELETE RESTRICT,
                project_id INTEGER REFERENCES projects(id) ON DELETE SET NULL,
                issue_date DATE NOT NULL,
                due_date DATE NOT NULL,
                status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
                subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
                tax_percent NUMERIC(5,2) NOT NULL DEFAULT 0,
                discount NUMERIC(14,2) NOT NULL DEFAULT 0,
                total NUMERIC(14,2) NOT NULL DEFAULT 0,
                amount_paid NUMERIC(14,2) NOT NULL DEFAULT 0,
                notes TEXT,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS invoice_items (
                id SERIAL PRIMARY KEY,
                invoice_id INTEGER NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
                description VARCHAR(300) NOT NULL,
                quantity NUMERIC(10,2) NOT NULL DEFAULT 1,
                unit_price NUMERIC(14,2) NOT NULL DEFAULT 0,
                line_total NUMERIC(14,2) NOT NULL DEFAULT 0
            )
        """);

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS payments (
                id SERIAL PRIMARY KEY,
                invoice_id INTEGER NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
                amount NUMERIC(14,2) NOT NULL,
                paid_at DATE NOT NULL,
                method VARCHAR(50),
                note TEXT,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS brief_analyses (
                id SERIAL PRIMARY KEY,
                project_id INTEGER REFERENCES projects(id) ON DELETE SET NULL,
                raw_brief TEXT NOT NULL,
                ai_result TEXT,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);

        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS reminders (
                id SERIAL PRIMARY KEY,
                invoice_id INTEGER NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
                channel VARCHAR(30) NOT NULL DEFAULT 'WHATSAPP',
                message TEXT NOT NULL,
                sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);
    }

    private void seedAdmin() {
        int count = Objects.requireNonNullElse(jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, adminUsername), 0);
        if (count == 0) {
            jdbc.update(
                    "INSERT INTO users (username, password_hash, full_name, role) VALUES (?, ?, ?, ?)",
                    adminUsername, passwordEncoder.encode(adminPassword), adminFullname, "ADMIN");
        }
    }
}
