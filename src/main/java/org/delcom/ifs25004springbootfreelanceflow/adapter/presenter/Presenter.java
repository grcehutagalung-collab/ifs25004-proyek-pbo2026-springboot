package org.delcom.ifs25004springbootfreelanceflow.adapter.presenter;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.InvoiceStatus;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public final class Presenter {
    private static final Map<InvoiceStatus, String> LABELS = new EnumMap<>(Map.of(
            InvoiceStatus.DRAFT, "Draft",
            InvoiceStatus.TERKIRIM, "Terkirim",
            InvoiceStatus.DIBAYAR_SEBAGIAN, "Dibayar sebagian",
            InvoiceStatus.LUNAS, "Lunas",
            InvoiceStatus.TELAT, "Telat",
            InvoiceStatus.BATAL, "Dibatalkan"));

    private Presenter() {}

    public static String rupiah(BigDecimal value) {
        return "Rp " + NumberFormat.getIntegerInstance(Locale.GERMANY).format(value);
    }

    public static String label(InvoiceStatus status) {
        return LABELS.get(status);
    }
}