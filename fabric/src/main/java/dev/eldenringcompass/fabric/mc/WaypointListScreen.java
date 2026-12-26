package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.style.IconColorMode;
import dev.eldenringcompass.core.style.StyleRegistry;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import java.util.List;

/**
 * In-game waypoint manager for the active world/server and dimension.
 */
public final class WaypointListScreen extends Screen {
    private static final int PAGE_SIZE = 5;
    private static final int ROW_HEIGHT = 26;
    private static final int PANEL_WIDTH = 340;

    private final Screen parent;
    private final EldenRingCompassCore core;
    private int page = 0;

    public WaypointListScreen(Screen parent, EldenRingCompassCore core) {
        super(Component.translatable("screen.eldenringcompass.waypoints_title"));
        this.parent = parent;
        this.core = core;
    }

    @Override
    protected void init() {
        clearWidgets();
        FabricIconManager.ensureLoaded(core);
        String dimension = activeDimension();
        List<Waypoint> list = core.waypoints().listForDimension(dimension);

        int maxPage = Math.max(0, (list.size() - 1) / PAGE_SIZE);
        if (page > maxPage) {
            page = maxPage;
        }

        int centerX = this.width / 2;
        int leftX = centerX - PANEL_WIDTH / 2;
        int startY = 44;

        int startIdx = page * PAGE_SIZE;
        int endIdx = Math.min(list.size(), startIdx + PAGE_SIZE);

        for (int i = startIdx; i < endIdx; i++) {
            Waypoint wp = list.get(i);
            int rowY = startY + (i - startIdx) * ROW_HEIGHT;
            int btnRight = leftX + PANEL_WIDTH;

            // Delete button
            addRenderableWidget(Button.builder(
                Component.translatable("gui.eldenringcompass.delete_short"),
                btn -> {
                    core.waypoints().delete(wp.id());
                    init();
                }
            ).bounds(btnRight - 22, rowY, 22, 20).build());

            // Edit button
            addRenderableWidget(Button.builder(
                Component.translatable("gui.eldenringcompass.edit"),
                btn -> this.minecraft.gui.setScreen(new WaypointEditScreen(this, core, wp, false))
            ).bounds(btnRight - 66, rowY, 42, 20).build());

            // Hide / Show toggle
            addRenderableWidget(Button.builder(
                Component.translatable(wp.visible() ? "gui.eldenringcompass.hide" : "gui.eldenringcompass.show"),
                btn -> {
                    core.waypoints().toggleVisibility(wp.id());
                    init();
                }
            ).bounds(btnRight - 118, rowY, 50, 20).build());
        }

        int footerY = Math.max(startY + PAGE_SIZE * ROW_HEIGHT + 12, this.height - 56);

        // Paging buttons
        if (maxPage > 0) {
            Button prev = Button.builder(Component.literal("<"), btn -> {
                if (page > 0) {
                    page--;
                    init();
                }
            }).bounds(leftX, footerY - 24, 24, 20).build();
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), btn -> {
                if (page < maxPage) {
                    page++;
                    init();
                }
            }).bounds(leftX + PANEL_WIDTH - 24, footerY - 24, 24, 20).build();
            next.active = page < maxPage;
            addRenderableWidget(next);
        }

        // Bottom actions: New Waypoint | Styles | Degrees Toggle | Close
        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.new_waypoint"),
            btn -> openNewWaypoint()
        ).bounds(leftX, footerY, 102, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.styles"),
            btn -> this.minecraft.gui.setScreen(new StyleSelectorScreen(this, core))
        ).bounds(leftX + 106, footerY, 72, 20).build());

        addRenderableWidget(Button.builder(
            degreesToggleLabel(),
            btn -> {
                core.settings().showHeadingDegrees = !core.settings().showHeadingDegrees;
                core.saveSettings();
                btn.setMessage(degreesToggleLabel());
            }
        ).bounds(leftX + 182, footerY, 92, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.close"),
            btn -> onClose()
        ).bounds(leftX + 278, footerY, 62, 20).build());
    }

    private void openNewWaypoint() {
        String dimension = activeDimension();
        BlockPos pos = this.minecraft.player != null ? this.minecraft.player.blockPosition() : BlockPos.ZERO;
        String defaultName = core.waypoints().nextDefaultName(
            dimension,
            Component.translatable("waypoint.eldenringcompass.default_prefix").getString()
        );
        Waypoint draft = Waypoint.create(
            defaultName,
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            dimension,
            WaypointPalette.DEFAULT_COLOR,
            "",
            true
        );
        this.minecraft.gui.setScreen(new WaypointEditScreen(this, core, draft, true));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int leftX = centerX - PANEL_WIDTH / 2;
        int startY = 44;
        String dimension = activeDimension();
        List<Waypoint> list = core.waypoints().listForDimension(dimension);

        graphics.centeredText(this.font, this.title, centerX, 16, 0xFFEBD9B4);
        graphics.centeredText(this.font, Component.literal(dimension), centerX, 28, 0xFF9C8E72);

        if (list.isEmpty()) {
            graphics.centeredText(
                this.font,
                Component.translatable("screen.eldenringcompass.no_waypoints"),
                centerX,
                startY + 46,
                0xFFB8A98A
            );
            return;
        }

        int maxPage = Math.max(0, (list.size() - 1) / PAGE_SIZE);
        int startIdx = page * PAGE_SIZE;
        int endIdx = Math.min(list.size(), startIdx + PAGE_SIZE);

        for (int i = startIdx; i < endIdx; i++) {
            Waypoint wp = list.get(i);
            int rowY = startY + (i - startIdx) * ROW_HEIGHT;

            // Waypoint PNG icon or fallback color badge with initial
            float alpha = wp.visible() ? 1.0f : 0.4f;
            IconColorMode mode = StyleRegistry.get(core.settings().styleId).iconColorMode();
            if (!FabricIconManager.drawIcon(graphics, wp.iconId(), leftX, rowY + 2, 18, alpha, mode, wp.color())) {
                int baseArgb = wp.resolveBadgeArgb(StyleRegistry.get(core.settings().styleId).reticleColor());
                int badgeColor = wp.visible() ? baseArgb : (0x66000000 | (baseArgb & 0x00FFFFFF));
                graphics.fill(leftX - 1, rowY + 1, leftX + 19, rowY + 21, 0xCC14110D);
                graphics.fill(leftX, rowY + 2, leftX + 18, rowY + 20, badgeColor);
                graphics.centeredText(this.font, wp.initial(), leftX + 9, rowY + 7, 0xFFFFFFFF);
            }

            // Name & coordinates
            int nameColor = wp.visible() ? 0xFFF3E6C8 : 0xFF888888;
            String coords = String.format("%d, %d, %d", Math.round(wp.x()), Math.round(wp.y()), Math.round(wp.z()));
            graphics.text(this.font, wp.name(), leftX + 24, rowY + 2, nameColor, true);
            graphics.text(this.font, coords, leftX + 24, rowY + 12, 0xFF9C8E72, true);
        }

        if (maxPage > 0) {
            int footerY = Math.max(startY + PAGE_SIZE * ROW_HEIGHT + 12, this.height - 56);
            String pageLabel = (page + 1) + " / " + (maxPage + 1);
            graphics.centeredText(this.font, pageLabel, centerX, footerY - 18, 0xFFD0C4AA);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private String activeDimension() {
        return FabricWorldContext.get().dimensionId().orElse("minecraft:overworld");
    }

    private Component degreesToggleLabel() {
        boolean on = core.settings().showHeadingDegrees;
        return Component.translatable(
            on ? "gui.eldenringcompass.degrees_on" : "gui.eldenringcompass.degrees_off"
        );
    }
}
