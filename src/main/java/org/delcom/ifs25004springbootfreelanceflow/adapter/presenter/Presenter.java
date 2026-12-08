package org.delcom.ifs25004springbootfreelanceflow.adapter.presenter;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.InvoiceStatus;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class Presenter {
    private Presenter() {}

    public static String rupiah(BigDecimal value) {
        return "Rp " + NumberFormat.getIntegerInstance(Locale.GERMANY).format(value);
    }

    public static String label(InvoiceStatus status) {
        return switch (status) {
            case DRAFT -> "Draft";
            case TERKIRIM -> "Terkirim";
            case DIBAYAR_SEBAGIAN -> "Dibayar sebagian";
            case LUNAS -> "Lunas";
            case TELAT -> "Telat";
            case BATAL -> "Dibatalkan";
        };
    }
}
