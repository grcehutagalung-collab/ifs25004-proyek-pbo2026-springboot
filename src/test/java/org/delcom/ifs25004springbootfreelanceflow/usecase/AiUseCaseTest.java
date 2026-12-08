package org.delcom.ifs25004springbootfreelanceflow.usecase;

import static org.delcom.ifs25004springbootfreelanceflow.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.adapter.ai.InMemoryFreelanceAiService;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiUseCaseTest {
    private InvoiceView view(long daysLate) {
        Invoice inv = new Invoice(1, 1, null, "INV-1", bd("100"), TODAY, TODAY, InvoiceStatus.TERKIRIM);
        return new InvoiceView(inv, BigDecimal.ZERO, bd("100"), InvoiceStatus.TELAT, daysLate, bd("1"), false);
    }

    @Test void breakBriefValidatesInput() {
        AiUseCase uc = new AiUseCase(new InMemoryFreelanceAiService());
        assertThrows(ValidationException.class, () -> uc.breakBrief(" "));
        assertThrows(ValidationException.class, () -> uc.breakBrief("terlalu pendek"));
        assertEquals(3, uc.breakBrief("Buatkan website toko online dengan katalog dan keranjang belanja").size());
    }

    @Test void reminderToneFollowsLateness() {
        List<ReminderRequest> seen = new ArrayList<>();
        AiUseCase uc = new AiUseCase(new InMemoryFreelanceAiService() {
            @Override public String draftReminder(ReminderRequest r) { seen.add(r); return "ok"; }
        });
        for (long d : new long[]{0, 3, 10, 40}) assertEquals("ok", uc.draftReminder(view(d), "Budi", "Web"));
        assertEquals(List.of("PENGINGAT_RAMAH", "RAMAH", "TEGAS", "PERINGATAN_AKHIR"), seen.stream().map(ReminderRequest::tone).toList());
        assertEquals("INV-1", seen.get(0).invoiceNumber());
    }
}
