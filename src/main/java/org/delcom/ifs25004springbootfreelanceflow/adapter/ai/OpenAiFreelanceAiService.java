package org.delcom.ifs25004springbootfreelanceflow.adapter.ai;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.MilestoneDraft;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.ReminderRequest;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.DomainException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IFreelanceAiService;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Adapter AI kompatibel OpenAI (OPENAI_ENDPOINT / OPENAI_KEY / OPENAI_MODEL). */
public class OpenAiFreelanceAiService implements IFreelanceAiService {
    static final String BRIEF_PROMPT = "Anda asisten proyek untuk freelancer mahasiswa. Pecah brief klien menjadi milestone. "
            + "Kembalikan HANYA JSON array: [{\"title\":string,\"steps\":string,\"estimatedHours\":int>0,"
            + "\"suggestedAmount\":number>0 (rupiah),\"reason\":string}]";
    static final String REMINDER_PROMPT = "Anda asisten penagihan untuk freelancer mahasiswa. Tulis satu pesan penagihan "
            + "singkat dalam Bahasa Indonesia yang sopan, siap disalin ke WhatsApp. Sesuaikan nada dengan field tone "
            + "(PENGINGAT_RAMAH, RAMAH, TEGAS, PERINGATAN_AKHIR). Balas hanya isi pesan.";

    private final HttpSender sender;
    private final String endpoint;
    private final String apiKey;
    private final String model;

    public OpenAiFreelanceAiService(HttpSender sender, String endpoint, String apiKey, String model) {
        this.sender = sender;
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override public List<MilestoneDraft> breakBrief(String brief) {
        String content = strip(chat(BRIEF_PROMPT, brief));
        List<MilestoneDraft> drafts = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(content);
            for (int i = 0; i < array.length(); i++) {
                parse(array.optJSONObject(i)).ifPresent(drafts::add);
            }
        } catch (JSONException e) {
            throw new DomainException("Hasil AI tidak berupa JSON yang valid");
        }
        if (drafts.isEmpty()) throw new DomainException("AI tidak mengembalikan milestone yang valid");
        return drafts;
    }

    @Override public String draftReminder(ReminderRequest r) {
        String user = new JSONObject().put("clientName", r.clientName()).put("projectTitle", r.projectTitle())
                .put("invoiceNumber", r.invoiceNumber()).put("remaining", r.remaining()).put("dueDate", r.dueDate().toString())
                .put("daysLate", r.daysLate()).put("penalty", r.penalty()).put("tone", r.tone()).toString();
        return chat(REMINDER_PROMPT, user).trim();
    }

    private Optional<MilestoneDraft> parse(JSONObject o) {
        if (o == null) return Optional.empty();
        String title = o.optString("title", "").trim();
        int hours = o.optInt("estimatedHours", 0);
        BigDecimal amount = o.optBigDecimal("suggestedAmount", BigDecimal.ZERO);
        if (title.isEmpty() || hours <= 0 || amount.signum() <= 0) return Optional.empty();
        return Optional.of(new MilestoneDraft(title, o.optString("steps", ""), hours, amount, o.optString("reason", "")));
    }

    
    /** Membuang pagar kode markdown (```json ... ```) dari jawaban AI, tanpa regex. */
    public static String strip(String text) {
        String t = text.strip();
        if (t.startsWith("```")) {
        int newline = t.indexOf('\n');
        t = newline < 0 ? t.substring(3) : t.substring(newline + 1);
    }
        if (t.endsWith("```")) t = t.substring(0, t.length() - 3);
        return t.strip();
    }


    private String chat(String system, String user) {
        JSONObject body = new JSONObject().put("model", model).put("messages", new JSONArray()
                .put(new JSONObject().put("role", "system").put("content", system))
                .put(new JSONObject().put("role", "user").put("content", user)));
        try {
            return new JSONObject(sender.post(endpoint, apiKey, body.toString())).getJSONArray("choices")
                    .getJSONObject(0).getJSONObject("message").getString("content");
        } catch (IOException | JSONException e) {
            throw new DomainException("Layanan AI gagal: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan AI dibatalkan");
        }
    }
}
