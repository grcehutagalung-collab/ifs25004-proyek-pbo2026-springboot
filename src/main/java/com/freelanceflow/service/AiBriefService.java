package com.freelanceflow.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Service
public class AiBriefService {
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${app.ai.endpoint:}")
    private String endpoint;
    @Value("${app.ai.key:}")
    private String apiKey;
    @Value("${app.ai.model:gpt-4o-mini}")
    private String model;

    public Map<String, Object> analyze(String brief) {
        if (endpoint == null || endpoint.isBlank() || apiKey == null || apiKey.isBlank()) {
            return fallback(brief);
        }
        try {
            return callAi(brief);
        } catch (Exception e) {
            Map<String, Object> fb = fallback(brief);
            fb.put("note", "AI eksternal tidak tersedia (" + e.getMessage() + "), hasil dibuat dengan analisis lokal.");
            return fb;
        }
    }

    private Map<String, Object> callAi(String brief) throws Exception {
        String system = "Kamu asisten untuk freelancer mahasiswa. Analisis brief proyek klien dan balas HANYA JSON valid dengan struktur: " +
                "{\"ringkasan\":string,\"deliverables\":[string],\"timeline\":[{\"fase\":string,\"durasi\":string,\"detail\":string}],\"estimasi_harga\":{" +
                "\"min\":number,\"max\":number,\"mata_uang\":\"IDR\",\"catatan\":string},\"risiko\":[string],\"pertanyaan_klarifikasi\":[string],\"aksi_selanjutnya\":[string]} " +
                "Gunakan Bahasa Indonesia, realistis untuk freelancer mahasiswa di Indonesia.";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.4);
        body.put("messages", List.of(
                Map.of("role", "system", "content", system),
                Map.of("role", "user", "content", "Brief proyek:\n" + brief)
        ));

        String json = mapper.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(40))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 300) {
            throw new RuntimeException("HTTP " + resp.statusCode());
        }
        JsonNode root = mapper.readTree(resp.body());
        String content = root.path("choices").path(0).path("message").path("content").asText();
        // strip code fences if any
        content = content.trim();
        if (content.startsWith("```")) {
            content = content.replaceAll("^```[a-zA-Z]*\\n?", "").replaceAll("```$", "").trim();
        }
        JsonNode parsed = mapper.readTree(content);
        return mapper.convertValue(parsed, Map.class);
    }

    public Map<String, Object> fallback(String brief) {
        String b = brief == null ? "" : brief.toLowerCase();
        List<String> deliverables = new ArrayList<>();
        if (b.contains("logo")) deliverables.add("Desain logo (utama + variasi)");
        if (b.contains("poster") || b.contains("banner")) deliverables.add("Desain poster/banner");
        if (b.contains("web") || b.contains("website") || b.contains("landing")) deliverables.add("Website/landing page responsif");
        if (b.contains("video")) deliverables.add("Video edit sesuai durasi brief");
        if (b.contains("foto")) deliverables.add("Paket foto/edit foto");
        if (b.contains("aplikasi") || b.contains("app")) deliverables.add("Aplikasi sesuai fitur yang diminta");
        if (deliverables.isEmpty()) {
            deliverables.add("Deliverable utama sesuai brief");
            deliverables.add("1x revisi minor");
            deliverables.add("File final siap pakai");
        }

        int complexity = 1;
        if (brief != null && brief.length() > 300) complexity++;
        if (brief != null && brief.length() > 700) complexity++;
        if (b.contains("urgent") || b.contains("cepat") || b.contains("besok")) complexity++;
        long min = 150000L * complexity;
        long max = 500000L * complexity + 250000L;

        List<Map<String, String>> timeline = new ArrayList<>();
        timeline.add(step("Brief & klarifikasi", "Hari 1", "Konfirmasi kebutuhan, referensi, dan ruang lingkup."));
        timeline.add(step("Pengerjaan draft", complexity == 1 ? "Hari 2-3" : "Hari 2-5", "Pengerjaan deliverable utama dan draft pertama."));
        timeline.add(step("Revisi", "Hari " + (complexity == 1 ? "4" : "6"), "Revisi berdasarkan feedback klien."));
        timeline.add(step("Final & serah terima", "Hari " + (complexity == 1 ? "5" : "7"), "Pengiriman file final dan invoice pelunasan."));

        List<String> risks = new ArrayList<>();
        risks.add("Ruang lingkup tidak jelas bisa menyebabkan revisi berlebih.");
        risks.add("Keterlambatan feedback klien dapat mundurkan deadline.");
        if (b.contains("urgent") || b.contains("cepat")) risks.add("Deadline ketat meningkatkan risiko kualitas/kelelahan.");

        List<String> questions = List.of(
                "Apa tujuan utama proyek ini dan target audiensnya?",
                "Apa referensi/gaya yang diinginkan?",
                "Berapa kali revisi yang termasuk dalam harga?",
                "Apa deadline pasti dan format file akhir yang dibutuhkan?",
                "Berapa budget kisaran klien?"
        );

        List<String> actions = List.of(
                "Kirim ringkasan pemahaman brief ke klien untuk konfirmasi.",
                "Tetapkan batas revisi dan ruang lingkup tertulis.",
                "Buat invoice DP (mis. 30-50%) sebelum mulai kerja."
        );

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ringkasan", makeSummary(brief));
        out.put("deliverables", deliverables);
        out.put("timeline", timeline);
        Map<String, Object> harga = new LinkedHashMap<>();
        harga.put("min", min);
        harga.put("max", max);
        harga.put("mata_uang", "IDR");
        harga.put("catatan", "Estimasi kasar untuk freelancer mahasiswa; sesuaikan dengan kompleksitas & revisi.");
        out.put("estimasi_harga", harga);
        out.put("risiko", risks);
        out.put("pertanyaan_klarifikasi", questions);
        out.put("aksi_selanjutnya", actions);
        out.put("sumber", "Analisis lokal (tanpa API AI)");
        return out;
    }

    private Map<String, String> step(String fase, String durasi, String detail) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("fase", fase); m.put("durasi", durasi); m.put("detail", detail);
        return m;
    }

    private String makeSummary(String brief) {
        if (brief == null || brief.isBlank()) return "Brief kosong.";
        String clean = brief.trim().replaceAll("\\s+", " ");
        if (clean.length() <= 180) return clean;
        return clean.substring(0, 177) + "...";
    }
}
