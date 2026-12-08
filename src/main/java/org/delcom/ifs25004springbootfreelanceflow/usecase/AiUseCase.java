package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.InvoiceView;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.MilestoneDraft;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.ReminderRequest;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IFreelanceAiService;
import java.util.List;

public class AiUseCase {
    public static final int MIN_BRIEF = 20;
    private final IFreelanceAiService ai;

    public AiUseCase(IFreelanceAiService ai) { this.ai = ai; }

    public List<MilestoneDraft> breakBrief(String brief) {
        String text = Validator.notBlank(brief, "Brief klien");
        if (text.length() < MIN_BRIEF) throw new ValidationException("Brief terlalu pendek (minimal " + MIN_BRIEF + " karakter)");
        return ai.breakBrief(text);
    }

    public String draftReminder(InvoiceView view, String clientName, String projectTitle) {
        return ai.draftReminder(new ReminderRequest(clientName, projectTitle, view.invoice().number(), view.remaining(),
                view.invoice().dueDate(), view.daysLate(), view.penalty(), tone(view)));
    }

    /** Nada pesan menyesuaikan tingkat keterlambatan. */
    static String tone(InvoiceView view) {
        long d = view.daysLate();
        if (d <= 0) return "PENGINGAT_RAMAH";
        if (d <= 7) return "RAMAH";
        if (d <= 30) return "TEGAS";
        return "PERINGATAN_AKHIR";
    }
}
