package dev.eldenringcompass.core.style;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Extensible registry of compass HUD styles.
 * Pre-registers the three built-in styles: {@code gray}, {@code gold}, and {@code dark}.
 */
public final class StyleRegistry {
    public static final String GRAY_ID = "gray";
    public static final String GOLD_ID = "gold";
    public static final String DARK_ID = "dark";
    public static final String DEFAULT_STYLE_ID = GOLD_ID;

    private static final Map<String, CompassStyle> STYLES = new LinkedHashMap<>();

    static {
        // 1. Gray: inspired by vanilla Minecraft UI panels and bevels
        register(new CompassStyle(
            GRAY_ID,
            "style.eldenringcompass.gray",
            0xB0373737, // translucent stone gray backdrop
            0x55A0A0A0, // light top bevel sheen
            0xDD8B8B8B, // crisp gray border
            0xDD1F1F1F, // dark bottom shadow bevel
            0xFFFFFFFF, // crisp vanilla white
            0xFFC6C6C6, // soft light gray
            0xFFE0E0E0, // heading readout
            0xFFFFFFFF, // focused waypoint label
            0xFFE6E6E6, // major ticks
            0xB0B0B0B0, // medium ticks
            0x668A8A8A, // minor ticks
            0xFFFFFFFF, // center reticle
            0xFFFFFFFF, // elevation arrows
            0xE01A1A1A, // badge outline
            OrnamentMode.VANILLA,
            IconColorMode.GRAYSCALE
        ));

        // 2. Gold: thin, ornate, Elden Ring-inspired aesthetic
        register(new CompassStyle(
            GOLD_ID,
            "style.eldenringcompass.gold",
            0x88100E0B, // warm deep umber-black backdrop
            0x28A8894C, // faint inner warm glow
            0xCC9E824D, // muted antique gold hairline
            0x88D4B77A, // filigree accent
            0xFFEBD9B4, // warm parchment ivory
            0xFFB8A98A, // muted aged gold-tan
            0xFFD9C7A3, // heading readout
            0xFFF3E6C8, // focused waypoint label
            0xFFD4B77A, // major ticks
            0x99A38F68, // medium ticks
            0x55857659, // minor ticks
            0xFFE3C57E, // center reticle
            0xFFEBD9B4, // elevation arrows
            0xDD14110D, // badge outline
            OrnamentMode.ORNATE,
            IconColorMode.ORIGINAL
        ));

        // 3. Dark: near-black, translucent, minimalist
        register(new CompassStyle(
            DARK_ID,
            "style.eldenringcompass.dark",
            0xB8070709, // near-black translucent backdrop
            0x00000000, // no sheen
            0x553A3D45, // faint hairline edge
            0x336E7482, // subtle accent
            0xFFF0F2F7, // clean off-white
            0xFF8E939E, // muted slate
            0xFFC8CDD6, // heading readout
            0xFFF5F7FA, // focused waypoint label
            0xFFB8BDC7, // major ticks
            0x77787D87, // medium ticks
            0x4050545C, // minor ticks
            0xFFE6EAF0, // center reticle
            0xFFE6EAF0, // elevation arrows
            0xDD050507, // badge outline
            OrnamentMode.MINIMAL,
            IconColorMode.DARK_MINIMAL
        ));
    }

    private StyleRegistry() {}

    /**
     * Registers or replaces a compass style. Custom addons or ports can call this at startup.
     */
    public static void register(CompassStyle style) {
        Objects.requireNonNull(style, "style");
        STYLES.put(style.id(), style);
    }

    public static boolean contains(String id) {
        return id != null && STYLES.containsKey(id);
    }

    public static String resolveId(String id) {
        if (contains(id)) {
            return id;
        }
        return contains(DEFAULT_STYLE_ID) ? DEFAULT_STYLE_ID : STYLES.keySet().iterator().next();
    }

    public static CompassStyle get(String id) {
        return STYLES.get(resolveId(id));
    }

    public static List<CompassStyle> all() {
        return List.copyOf(new ArrayList<>(STYLES.values()));
    }

    public static CompassStyle next(String currentId) {
        List<CompassStyle> list = all();
        String resolved = resolveId(currentId);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(resolved)) {
                return list.get((i + 1) % list.size());
            }
        }
        return list.getFirst();
    }
}
