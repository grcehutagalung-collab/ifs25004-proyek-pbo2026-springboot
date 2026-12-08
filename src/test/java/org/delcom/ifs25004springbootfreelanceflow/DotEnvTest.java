package org.delcom.ifs25004springbootfreelanceflow;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DotEnvTest {
    @Test void parseHandlesCommentsQuotesAndInvalidLines() {
        Map<String, String> m = DotEnv.parse(List.of("# komentar", "", "tanpa-sama-dengan", "=kosong", "A=1", " B = dua ",
                "C=\"tiga\"", "D='empat'", "E=\"x'", "F=a", "G="));
        assertEquals("1", m.get("A"));
        assertEquals("dua", m.get("B"));
        assertEquals("tiga", m.get("C"));
        assertEquals("empat", m.get("D"));
        assertEquals("\"x'", m.get("E"));
        assertEquals("a", m.get("F"));
        assertEquals("", m.get("G"));
        assertEquals(7, m.size());
    }

    @Test void loadSetsPropertiesWithoutOverridingExisting(@TempDir Path dir) throws Exception {
        DotEnv.load(dir.resolve("tidak-ada.env"));
        Path file = dir.resolve(".env");
        Files.writeString(file, "FF_TEST_KEY_1=satu\nFF_TEST_KEY_2=dua\nPATH=bukan-ini\n");
        System.setProperty("FF_TEST_KEY_2", "tetap");
        try {
            DotEnv.load(file);
            assertEquals("satu", System.getProperty("FF_TEST_KEY_1"));
            assertEquals("tetap", System.getProperty("FF_TEST_KEY_2"));
            assertNull(System.getProperty("PATH"));
        } finally {
            System.clearProperty("FF_TEST_KEY_1");
            System.clearProperty("FF_TEST_KEY_2");
        }
    }

    @Test void loadWrapsIoErrors(@TempDir Path dir) {
        assertThrows(IllegalStateException.class, () -> DotEnv.load(dir));
    }
}
