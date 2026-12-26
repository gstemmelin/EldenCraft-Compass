package dev.eldenringcompass.core.style;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IconColorModeTest {
    @Test
    void assignsMatchingIconModesToBuiltInStyles() {
        assertEquals(IconColorMode.GRAYSCALE, StyleRegistry.get(StyleRegistry.GRAY_ID).iconColorMode());
        assertEquals(IconColorMode.ORIGINAL, StyleRegistry.get(StyleRegistry.GOLD_ID).iconColorMode());
        assertEquals(IconColorMode.DARK_MINIMAL, StyleRegistry.get(StyleRegistry.DARK_ID).iconColorMode());
    }

    @Test
    void transformsPixelsWhilePreservingTransparency() {
        int transparent = 0x00D9B45A;
        assertEquals(transparent, IconColorMode.GRAYSCALE.transformArgb(transparent));
        assertEquals(transparent, IconColorMode.DARK_MINIMAL.transformArgb(transparent));

        int warmGold = 0xFFD9B45A;
        assertEquals(warmGold, IconColorMode.ORIGINAL.transformArgb(warmGold));

        int gray = IconColorMode.GRAYSCALE.transformArgb(warmGold);
        int gr = (gray >>> 16) & 0xFF;
        int gg = (gray >>> 8) & 0xFF;
        int gb = gray & 0xFF;
        assertEquals(0xFF, (gray >>> 24) & 0xFF);
        assertEquals(gr, gg);
        assertEquals(gg, gb);

        int dark = IconColorMode.DARK_MINIMAL.transformArgb(warmGold);
        int dr = (dark >>> 16) & 0xFF;
        int db = dark & 0xFF;
        assertEquals(0xFF, (dark >>> 24) & 0xFF);
        assertTrue(db >= dr);
        assertNotEquals(warmGold, dark);
    }
}
