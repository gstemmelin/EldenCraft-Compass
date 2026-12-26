package dev.eldenringcompass.core.icon;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IconRegistryTest {
    @Test
    void sanitizesFilenamesAndPrettyPrintsIds() {
        assertEquals("grace", IconRegistry.sanitizeIconId("grace.png"));
        assertEquals("dark_tower", IconRegistry.sanitizeIconId("Dark-Tower.PNG"));
        assertEquals("my_icon", IconRegistry.sanitizeIconId("folder/My Icon!.png"));
        assertEquals("", IconRegistry.sanitizeIconId("   .png"));

        assertEquals("Grace", IconRegistry.prettyName("grace"));
        assertEquals("Dark Tower", IconRegistry.prettyName("dark_tower"));
    }

    @Test
    void storesSortedIconsAndFindsById() {
        IconRegistry registry = new IconRegistry();
        registry.replaceAll(List.of(
            new WaypointIcon("skull", null, IconSource.BUILTIN),
            new WaypointIcon("boss", null, IconSource.BUILTIN),
            new WaypointIcon("custom_pin", null, IconSource.EXTERNAL)
        ));

        assertEquals(List.of("boss", "custom_pin", "skull"), registry.all().stream().map(WaypointIcon::id).toList());
        assertTrue(registry.find("skull").isPresent());
        assertEquals(IconSource.EXTERNAL, registry.find("custom_pin").orElseThrow().source());
    }
}
