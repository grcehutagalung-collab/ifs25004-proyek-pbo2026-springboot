package org.delcom.ifs25004springbootfreelanceflow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

public final class TestSupport {
    private TestSupport() {}

    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-08T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    public static BigDecimal bd(String v) { return new BigDecimal(v); }

    public static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, bd(expected).compareTo(actual), "diharapkan " + expected + " tetapi " + actual);
    }
}
