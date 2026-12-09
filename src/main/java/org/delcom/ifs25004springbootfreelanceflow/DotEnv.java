package org.delcom.ifs25004springbootfreelanceflow;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Membaca file .env lalu menjadikannya system property (environment asli tetap diutamakan). */
public final class DotEnv {
    private DotEnv() {}

    public static Map<String, String> parse(List<String> lines) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String raw : lines) {
            String line = raw.trim();
            int eq = line.indexOf('=');
            if (line.isEmpty() || line.startsWith("#") || eq < 1) continue;
            String value = line.substring(eq + 1).trim();
            map.put(line.substring(0, eq).trim(), isQuoted(value) ? value.substring(1, value.length() - 1) : value);
        }
        return map;
    }

    private static boolean isQuoted(String value) {
        if (value.length() < 2) return false;
        char first = value.charAt(0);
        return (first == '"' || first == '\'') && value.charAt(value.length() - 1) == first;
    }

    public static void load(Path file) {
        if (!Files.exists(file)) return;
        try {
            parse(Files.readAllLines(file)).forEach((k, v) -> {
                if (System.getenv(k) == null && System.getProperty(k) == null) System.setProperty(k, v);
            });
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca " + file, e);
        }
    }
}