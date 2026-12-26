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

    @Test
    void tintsIconsTowardExplicitWaypointColorKeepingTransparencyAndHighlights() {
        assertEquals(0x00123456, IconColorMode.tintArgb(0x00123456, 0xFF0000));

        int midTone = IconColorMode.tintArgb(0xFF909090, 0x5A9BD9); // azure
        int mr = (midTone >>> 16) & 0xFF;
        int mg = (midTone >>> 8) & 0xFF;
        int mb = midTone & 0xFF;
        assertEquals(0xFF, (midTone >>> 24) & 0xFF);
        assertTrue(mb > mr && mb > mg);

        int highlight = IconColorMode.tintArgb(0xFFFFFFFF, 0xC94C4C); // crimson
        int hr = (highlight >>> 16) & 0xFF;
        int hg = (highlight >>> 8) & 0xFF;
        assertTrue(hr > hg);
    }
}
