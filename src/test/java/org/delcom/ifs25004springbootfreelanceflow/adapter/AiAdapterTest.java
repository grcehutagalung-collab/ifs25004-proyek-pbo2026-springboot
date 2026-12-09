package org.delcom.ifs25004springbootfreelanceflow.adapter;

import static org.delcom.ifs25004springbootfreelanceflow.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.adapter.ai.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.MilestoneDraft;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.ReminderRequest;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.DomainException;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class AiAdapterTest {
    private static String reply(String content) {
        return new JSONObject().put("choices", new JSONArray().put(new JSONObject()
                .put("message", new JSONObject().put("content", content)))).toString();
    }

    private static OpenAiFreelanceAiService with(HttpSender sender) {
        return new OpenAiFreelanceAiService(sender, "http://x", "key", "model");
    }

    private static final ReminderRequest REQ = new ReminderRequest("Budi", "Web", "INV-1", bd("100"), TODAY, 3, bd("1"), "RAMAH");

    @Test void breakBriefParsesFencedJsonAndDropsInvalidItems() {
        String json = "```json\n[{\"title\":\"Desain\",\"steps\":\"s\",\"estimatedHours\":4,\"suggestedAmount\":100000,\"reason\":\"r\"},"
                + "{\"title\":\" \",\"estimatedHours\":4,\"suggestedAmount\":1},"
                + "{\"title\":\"NolJam\",\"estimatedHours\":0,\"suggestedAmount\":1},"
                + "{\"title\":\"NolRupiah\",\"estimatedHours\":2,\"suggestedAmount\":0}, 5]\n```";
        List<MilestoneDraft> drafts = with((u, k, b) -> reply(json)).breakBrief("brief");
        assertEquals(1, drafts.size());
        assertEquals("Desain", drafts.get(0).title());
        assertEquals(4, drafts.get(0).estimatedHours());
    }

    @Test void breakBriefFailsOnBadOutput() {
        assertThrows(DomainException.class, () -> with((u, k, b) -> reply("[]")).breakBrief("x"));
        assertThrows(DomainException.class, () -> with((u, k, b) -> reply("bukan json")).breakBrief("x"));
    }

    @Test void transportErrorsBecomeDomainExceptions() {
        assertThrows(DomainException.class, () -> with((u, k, b) -> { throw new IOException("down"); }).breakBrief("x"));
        assertThrows(DomainException.class, () -> with((u, k, b) -> "bukan json").breakBrief("x"));
        assertThrows(DomainException.class, () -> with((u, k, b) -> { throw new InterruptedException(); }).breakBrief("x"));
        assertTrue(Thread.interrupted());
    }

    @Test void draftReminderReturnsTrimmedText() {
        assertEquals("Halo Budi", with((u, k, b) -> reply("  Halo Budi \n")).draftReminder(REQ));
    }

    @Test void stripRemovesFences() {
        assertEquals("[1]", OpenAiFreelanceAiService.strip("```\n[1]\n```"));
        assertEquals("[1]", OpenAiFreelanceAiService.strip("[1]"));
        assertEquals("[1]", OpenAiFreelanceAiService.strip("```[1]```"));
        assertEquals("[1]", OpenAiFreelanceAiService.strip("  ```json\n[1]  "));
    }

    @Test void inMemoryServiceIsDeterministic() {
        InMemoryFreelanceAiService ai = new InMemoryFreelanceAiService();
        assertEquals(3, ai.breakBrief("apa saja").size());
        assertTrue(ai.draftReminder(REQ).contains("INV-1"));
    }

    @Test void jdkHttpSenderHandlesSuccessAndErrors() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", ex -> {
            byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.createContext("/fail", ex -> { ex.sendResponseHeaders(500, -1); ex.close(); });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            JdkHttpSender sender = new JdkHttpSender();
            assertEquals("{\"ok\":true}", sender.post(base + "/ok", "k", "{}"));
            assertThrows(IOException.class, () -> sender.post(base + "/fail", "k", "{}"));
        } finally {
            server.stop(0);
        }
    }
}