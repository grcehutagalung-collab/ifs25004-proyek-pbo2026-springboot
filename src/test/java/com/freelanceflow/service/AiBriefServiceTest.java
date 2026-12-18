package com.freelanceflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiBriefServiceTest {
    private static final ObjectMapper JSON = new ObjectMapper();

    private AiBriefService service;
    private HttpServer server;
    private final AtomicReference<String> lastAuth = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        service = new AiBriefService();
        ReflectionTestUtils.setField(service, "model", "test-model");
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String serve(String path, int status, String body) throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext(path, exchange -> {
            lastAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            reply(exchange, status, body);
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String aiEnvelope(String content) throws IOException {
        return JSON.writeValueAsString(Map.of("choices",
                List.of(Map.of("message", Map.of("content", content)))));
    }

    private void configure(String endpoint, String key) {
        ReflectionTestUtils.setField(service, "endpoint", endpoint);
        ReflectionTestUtils.setField(service, "apiKey", key);
    }

    // ---------- analyze(): memilih fallback ----------

    @Test
    void usesLocalAnalysisWhenEndpointIsMissing() {
        configure(null, "key");
        assertEquals("Analisis lokal (tanpa API AI)", service.analyze("buat logo").get("sumber"));
        configure("  ", "key");
        assertEquals("Analisis lokal (tanpa API AI)", service.analyze("buat logo").get("sumber"));
    }

    @Test
    void usesLocalAnalysisWhenKeyIsMissing() {
        configure("http://localhost:1/x", null);
        assertEquals("Analisis lokal (tanpa API AI)", service.analyze("buat logo").get("sumber"));
        configure("http://localhost:1/x", "");
        assertFalse(service.analyze("buat logo").containsKey("note"));
    }

    // ---------- analyze(): memanggil AI ----------

    @Test
    void returnsParsedAiResponse() throws Exception {
        String url = serve("/ok", 200, aiEnvelope("{\"ringkasan\":\"dari AI\"}"));
        configure(url, "rahasia");

        Map<String, Object> result = service.analyze("Buat logo");

        assertEquals("dari AI", result.get("ringkasan"));
        assertFalse(result.containsKey("note"));
        assertEquals("Bearer rahasia", lastAuth.get());
        assertTrue(lastBody.get().contains("test-model"));
        assertTrue(lastBody.get().contains("Buat logo"));
    }

    @Test
    void stripsMarkdownCodeFences() throws Exception {
        String url = serve("/fenced", 200, aiEnvelope("```json\n{\"ringkasan\":\"berpagar\"}\n```"));
        configure(url, "k");
        assertEquals("berpagar", service.analyze("Buat logo").get("ringkasan"));
    }

    @Test
    void fallsBackWithNoteOnHttpError() throws Exception {
        String url = serve("/boom", 500, "{\"error\":\"x\"}");
        configure(url, "k");
        Map<String, Object> result = service.analyze("Buat logo");
        assertEquals("Analisis lokal (tanpa API AI)", result.get("sumber"));
        assertTrue(String.valueOf(result.get("note")).contains("HTTP 500"));
    }

    @Test
    void fallsBackWithNoteOnInvalidAiContent() throws Exception {
        String url = serve("/bad", 200, aiEnvelope("ini bukan json"));
        configure(url, "k");
        Map<String, Object> result = service.analyze("Buat logo");
        assertNotNull(result.get("note"));
        assertEquals("Analisis lokal (tanpa API AI)", result.get("sumber"));
    }

    // ---------- fallback() ----------

    @Test
    @SuppressWarnings("unchecked")
    void fallbackForNullBriefUsesDefaults() {
        Map<String, Object> r = service.fallback(null);

        assertEquals("Brief kosong.", r.get("ringkasan"));
        assertEquals(3, ((List<?>) r.get("deliverables")).size());
        List<Map<String, String>> timeline = (List<Map<String, String>>) r.get("timeline");
        assertEquals(4, timeline.size());
        assertEquals("Hari 2-3", timeline.get(1).get("durasi"));
        assertEquals("Hari 4", timeline.get(2).get("durasi"));
        assertEquals("Hari 5", timeline.get(3).get("durasi"));
        Map<String, Object> harga = (Map<String, Object>) r.get("estimasi_harga");
        assertEquals(150000L, harga.get("min"));
        assertEquals(750000L, harga.get("max"));
        assertEquals("IDR", harga.get("mata_uang"));
        assertEquals(2, ((List<?>) r.get("risiko")).size());
        assertEquals(5, ((List<?>) r.get("pertanyaan_klarifikasi")).size());
        assertEquals(3, ((List<?>) r.get("aksi_selanjutnya")).size());
    }

    @Test
    void fallbackForBlankBrief() {
        assertEquals("Brief kosong.", service.fallback("   ").get("ringkasan"));
    }

    @Test
    void fallbackDetectsEveryDeliverableKeyword() {
        Map<String, Object> r = service.fallback("Butuh LOGO, poster, website, video, foto dan aplikasi");
        assertEquals(6, ((List<?>) r.get("deliverables")).size());
    }

    @Test
    void fallbackDetectsAlternativeKeywords() {
        assertEquals(List.of("Desain poster/banner"), service.fallback("pasang banner").get("deliverables"));
        assertEquals(List.of("Website/landing page responsif"), service.fallback("landing saja").get("deliverables"));
        assertEquals(List.of("Aplikasi sesuai fitur yang diminta"), service.fallback("app kasir").get("deliverables"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void fallbackRaisesComplexityForLongOrUrgentBriefs() {
        String longBrief = "kata ".repeat(70);               // 350 karakter
        Map<String, Object> medium = service.fallback(longBrief);
        Map<String, Object> harga = (Map<String, Object>) medium.get("estimasi_harga");
        assertEquals(300000L, harga.get("min"));
        assertEquals(1250000L, harga.get("max"));
        List<Map<String, String>> timeline = (List<Map<String, String>>) medium.get("timeline");
        assertEquals("Hari 2-5", timeline.get(1).get("durasi"));
        assertEquals("Hari 6", timeline.get(2).get("durasi"));
        assertEquals("Hari 7", timeline.get(3).get("durasi"));

        String hugeUrgent = "kata ".repeat(150) + "urgent";  // > 700 karakter + urgent
        Map<String, Object> hard = service.fallback(hugeUrgent);
        assertEquals(600000L, ((Map<String, Object>) hard.get("estimasi_harga")).get("min"));
        assertEquals(3, ((List<?>) hard.get("risiko")).size());
    }

    @Test
    void fallbackBesokRaisesComplexityWithoutExtraRisk() {
        Map<String, Object> r = service.fallback("selesai besok");
        assertEquals(2, ((List<?>) r.get("risiko")).size());
        @SuppressWarnings("unchecked")
        Map<String, Object> harga = (Map<String, Object>) r.get("estimasi_harga");
        assertEquals(300000L, harga.get("min"));
    }

    @Test
    void fallbackSummaryIsNormalisedAndTruncated() {
        assertEquals("a b c", service.fallback("  a   b\n c ").get("ringkasan"));

        String summary = (String) service.fallback("x".repeat(200)).get("ringkasan");
        assertEquals(180, summary.length());
        assertTrue(summary.endsWith("..."));

        assertEquals("y".repeat(180), service.fallback("y".repeat(180)).get("ringkasan"));
    }
}
