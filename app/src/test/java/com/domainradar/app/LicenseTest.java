package com.domainradar.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The key rules the app itself runs. */
public class LicenseTest {

    /** The key that was rejected on the phone. It must pass here. */
    @Test
    public void demoKeyIsAccepted() {
        String key = "DR-RADR-2026-5GDO";
        assertNull(License.reason(key));
        assertTrue(License.valid(key));
    }

    @Test
    public void checksumMatchesKnownVector() {
        assertEquals("5GDO", License.checksum("RADR2026"));
    }

    @Test
    public void generatedKeysAreAccepted() {
        String[] bodies = {"RADR", "2026", "ABCD", "ZZZZ", "9999", "A1B2", "0000", "QQ88"};
        for (String a : bodies) {
            for (String b : bodies) {
                String key = License.make(a + b);
                assertTrue("should accept " + key, License.valid(key));
            }
        }
    }

    @Test
    public void lowercaseSpacesAndMissingDashesAreAccepted() {
        assertTrue(License.valid("dr-radr-2026-5gdo"));
        assertTrue(License.valid("  DR-RADR-2026-5GDO  "));
        assertTrue(License.valid("DRRADR20265GDO"));
        assertTrue(License.valid("DR RADR 2026 5GDO"));
    }

    @Test
    public void arabicIndicDigitsAreReadAsAscii() {
        assertTrue(License.valid("DR-RADR-\u0662\u0660\u0662\u0666-5GDO"));
        assertTrue(License.valid("DR-RADR-\u06F2\u06F0\u06F2\u06F6-5GDO"));
    }

    @Test
    public void invisibleMarksAreIgnored() {
        assertTrue(License.valid("DR-RADR-2026-5GDO\u200F"));
        assertTrue(License.valid("\u200E DR-RADR-2026-5GDO \u200E"));
        assertTrue(License.valid("DR-RADR-2026-5GDO\uFEFF"));
    }

    @Test
    public void wrongChecksumIsRejected() {
        String key = License.make("RADR2026");
        String broken = key.substring(0, key.length() - 1) + (key.endsWith("A") ? "B" : "A");
        assertEquals(License.CHECKSUM_WRONG, License.reason(broken));
    }

    @Test
    public void shortOrLongKeysAreRejected() {
        assertEquals(License.LENGTH_WRONG, License.reason("DR-RADR-2026"));
        assertEquals(License.LENGTH_WRONG, License.reason("DR-RADR-2026-5GDO-EXTRA"));
        assertEquals(License.EMPTY, License.reason("   "));
        assertEquals(License.EMPTY, License.reason(null));
    }

    @Test
    public void wrongPrefixIsRejected() {
        assertEquals(License.PREFIX_WRONG, License.reason("XX-RADR-2026-5GDO"));
    }

    @Test
    public void formatRoundTrip() {
        String key = License.make("RADR2026");
        assertEquals("DR-RADR-2026-5GDO", key);
        assertEquals(key, License.format(License.normalize(key)));
    }

    @Test
    public void maskHidesTheMiddle() {
        assertFalse(License.mask("DR-RADR-2026-5GDO").contains("RADR2026"));
    }
}
