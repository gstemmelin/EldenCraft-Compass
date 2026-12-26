package dev.eldenringcompass.core.compass;

import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompassMathTest {
    @Test
    void normalizesAndWrapsDegrees() {
        assertEquals(0.0, CompassMath.normalizeDegrees(0.0), 1e-6);
        assertEquals(0.0, CompassMath.normalizeDegrees(360.0), 1e-6);
        assertEquals(0.0, CompassMath.normalizeDegrees(-360.0), 1e-6);
        assertEquals(270.0, CompassMath.normalizeDegrees(-90.0), 1e-6);
        assertEquals(45.0, CompassMath.normalizeDegrees(405.0), 1e-6);

        assertEquals(-180.0, CompassMath.wrapDegrees(180.0), 1e-6);
        assertEquals(90.0, CompassMath.wrapDegrees(-270.0), 1e-6);
        assertEquals(-90.0, CompassMath.wrapDegrees(270.0), 1e-6);
        assertEquals(0.0, CompassMath.wrapDegrees(360.0), 1e-6);
    }

    @Test
    void convertsMinecraftYawToStandardCompassDegrees() {
        assertEquals(0.0, CompassMath.minecraftYawToCompassDegrees(180.0), 1e-6);   // North
        assertEquals(90.0, CompassMath.minecraftYawToCompassDegrees(270.0), 1e-6);  // East
        assertEquals(90.0, CompassMath.minecraftYawToCompassDegrees(-90.0), 1e-6);  // East (neg)
        assertEquals(180.0, CompassMath.minecraftYawToCompassDegrees(0.0), 1e-6);   // South
        assertEquals(270.0, CompassMath.minecraftYawToCompassDegrees(90.0), 1e-6);  // West
    }

    @Test
    void computesYawToWorldOffset() {
        assertEquals(180.0, CompassMath.yawToOffset(0.0, -10.0), 1e-6); // North (-Z)
        assertEquals(270.0, CompassMath.yawToOffset(10.0, 0.0), 1e-6);  // East (+X)
        assertEquals(0.0, CompassMath.yawToOffset(0.0, 10.0), 1e-6);    // South (+Z)
        assertEquals(90.0, CompassMath.yawToOffset(-10.0, 0.0), 1e-6);  // West (-X)
    }

    @Test
    void computesEdgeFadeAndAlpha() {
        assertEquals(1.0f, CompassMath.edgeFadeFactor(0.0, 0.2), 1e-5f);
        assertEquals(1.0f, CompassMath.edgeFadeFactor(0.75, 0.2), 1e-5f);
        assertEquals(0.0f, CompassMath.edgeFadeFactor(1.0, 0.2), 1e-5f);
        assertEquals(0.0f, CompassMath.edgeFadeFactor(-1.1, 0.2), 1e-5f);
        float midFade = CompassMath.edgeFadeFactor(0.9, 0.2);
        assertTrue(midFade > 0.0f && midFade < 1.0f);

        assertEquals(0x80FFFFFF, CompassMath.withAlpha(0xFFFFFFFF, 0.5f));
        assertEquals(0x00123456, CompassMath.withAlpha(0xFF123456, 0.0f));

        // High-contrast ink picks dark text on bright backgrounds and light text on dark backgrounds
        assertEquals(0xFF14161A, CompassMath.contrastTextColor(0xFFE6EAF0));
        assertEquals(0xFFF7F8FA, CompassMath.contrastTextColor(0xFF1A1612));
    }

    @Test
    void placesWestLeftAndEastRightWhenFacingNorth() {
        CompassLayout layout = CompassLayoutCalculator.calculate(180.0, 260.0, 200.0, 0.2, true);
        assertEquals(0, layout.headingDegrees());

        Map<CardinalDirection, Float> offsets = layout.cardinals().stream()
            .collect(Collectors.toMap(CompassLayout.CardinalMarker::direction, CompassLayout.CardinalMarker::offsetX));

        assertEquals(0.0f, offsets.get(CardinalDirection.N), 1e-3f);
        assertTrue(offsets.get(CardinalDirection.W) < 0.0f);
        assertTrue(offsets.get(CardinalDirection.NW) < 0.0f);
        assertTrue(offsets.get(CardinalDirection.NE) > 0.0f);
        assertTrue(offsets.get(CardinalDirection.E) > 0.0f);
        assertTrue(!layout.ticks().isEmpty());
    }

    @Test
    void wrapsSmoothlyAcrossSouthZeroBoundary() {
        CompassLayout layout = CompassLayoutCalculator.calculate(359.0, 260.0, 180.0, 0.2, false);
        assertEquals(179, layout.headingDegrees());

        Map<CardinalDirection, Float> offsets = layout.cardinals().stream()
            .collect(Collectors.toMap(CompassLayout.CardinalMarker::direction, CompassLayout.CardinalMarker::offsetX));

        assertTrue(offsets.get(CardinalDirection.S) > 0.0f);
        assertTrue(offsets.get(CardinalDirection.SE) < 0.0f);
        assertTrue(layout.ticks().isEmpty());
    }
}
