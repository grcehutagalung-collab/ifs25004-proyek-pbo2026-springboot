package org.delcom.ifs25004springbootfreelanceflow.adapter.ai;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.MilestoneDraft;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.ReminderRequest;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IFreelanceAiService;
import java.math.BigDecimal;
import java.util.List;

/** Pengganti AI untuk test/CI dan mode lokal tanpa OPENAI_KEY (tidak memanggil API nyata). */
public class InMemoryFreelanceAiService implements IFreelanceAiService {
    @Override public List<MilestoneDraft> breakBrief(String brief) {
        return List.of(
                new MilestoneDraft("Analisis kebutuhan dan desain", "Diskusi kebutuhan; buat wireframe", 8, new BigDecimal("500000"), "Tahap awal"),
                new MilestoneDraft("Pengembangan fitur utama", "Implementasi fitur inti", 24, new BigDecimal("1500000"), "Pekerjaan terbesar"),
                new MilestoneDraft("Pengujian dan serah terima", "Uji fungsi; revisi; deploy", 8, new BigDecimal("500000"), "Penutup proyek"));
    }

    @Override public String draftReminder(ReminderRequest r) {
        return "Halo " + r.clientName() + ", pengingat untuk invoice " + r.invoiceNumber() + " proyek " + r.projectTitle()
                + " sebesar Rp" + r.remaining().toPlainString() + " (jatuh tempo " + r.dueDate() + "). Terima kasih.";
    }
}
