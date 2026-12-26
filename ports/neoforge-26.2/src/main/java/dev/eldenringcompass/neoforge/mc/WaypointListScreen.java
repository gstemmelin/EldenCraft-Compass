package dev.eldenringcompass.neoforge.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.style.CompassStyle;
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
 * Theme-adaptive in-game waypoint manager for the active world/server and dimension.
 */
public final class WaypointListScreen extends Screen {
    private static final int PAGE_SIZE = 5;
    private static final int ROW_HEIGHT = 28;
    private static final int PANEL_W = 368;
    private static final int PANEL_H = 228;
    private static final int PAD_X = 14;

    private final Screen parent;
    private final EldenRingCompassCore core;
    private int page = 0;

    public WaypointListScreen(Screen parent, EldenRingCompassCore core) {
        super(Component.translatable("screen.eldenringcompass.waypoints_title"));
        this.parent = parent;
        this.core = core;
    }

    private CompassStyle activeStyle() {
        return StyleRegistry.get(core.settings().styleId);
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

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = Math.max(10, (this.height - PANEL_H) / 2);
        int leftX = panelX + PAD_X;
        int btnRight = panelX + PANEL_W - PAD_X;
        int startY = panelY + 42;

        int startIdx = page * PAGE_SIZE;
        int endIdx = Math.min(list.size(), startIdx + PAGE_SIZE);

        for (int i = startIdx; i < endIdx; i++) {
            Waypoint wp = list.get(i);
            int rowY = startY + (i - startIdx) * ROW_HEIGHT + 3;

            addRenderableWidget(ThemedButton.create(
                btnRight - 22, rowY, 20, 18,
                Component.translatable("gui.eldenringcompass.delete_short"),
                btn -> {
                    core.waypoints().delete(wp.id());
                    init();
                },
                this::activeStyle
            ));

            addRenderableWidget(ThemedButton.create(
                btnRight - 66, rowY, 42, 18,
                Component.translatable("gui.eldenringcompass.edit"),
                btn -> this.minecraft.gui.setScreen(new WaypointEditScreen(this, core, wp, false)),
                this::activeStyle
            ));

            addRenderableWidget(ThemedButton.create(
                btnRight - 120, rowY, 52, 18,
                Component.translatable(wp.visible() ? "gui.eldenringcompass.hide" : "gui.eldenringcompass.show"),
                btn -> {
                    core.waypoints().toggleVisibility(wp.id());
                    init();
                },
                this::activeStyle
            ));
        }

        int footerY = panelY + PANEL_H - 28;
        if (maxPage > 0) {
            Button prev = ThemedButton.create(
                leftX, footerY - 22, 22, 18,
                Component.literal("<"),
                btn -> {
                    if (page > 0) {
                        page--;
                        init();
                    }
                },
                this::activeStyle
            );
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = ThemedButton.create(
                btnRight - 22, footerY - 22, 22, 18,
                Component.literal(">"),
                btn -> {
                    if (page < maxPage) {
                        page++;
                        init();
                    }
                },
                this::activeStyle
            );
            next.active = page < maxPage;
            addRenderableWidget(next);
        }

        addRenderableWidget(ThemedButton.primary(
            leftX, footerY, 96, 20,
            Component.translatable("gui.eldenringcompass.new_waypoint"),
            btn -> openNewWaypoint(),
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            leftX + 102, footerY, 72, 20,
            Component.translatable("gui.eldenringcompass.styles"),
            btn -> this.minecraft.gui.setScreen(new StyleSelectorScreen(this, core)),
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            leftX + 180, footerY, 76, 20,
            Component.translatable("gui.eldenringcompass.settings"),
            btn -> this.minecraft.gui.setScreen(new ConfigScreen(this, core)),
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            btnRight - 76, footerY, 76, 20,
            Component.translatable("gui.eldenringcompass.close"),
            btn -> onClose(),
            this::activeStyle
        ));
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
        CompassStyle style = activeStyle();
        graphics.fill(0, 0, this.width, this.height, ThemeChrome.dimBackdrop(style));

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = Math.max(10, (this.height - PANEL_H) / 2);
        int centerX = this.width / 2;
        int leftX = panelX + PAD_X;
        int innerW = PANEL_W - PAD_X * 2;
        int startY = panelY + 42;
        String dimension = activeDimension();
        List<Waypoint> list = core.waypoints().listForDimension(dimension);

        ThemeChrome.drawPanel(graphics, style, panelX, panelY, PANEL_W, PANEL_H);
        ThemeChrome.drawHeader(
            graphics, this.font, style, this.title,
            Component.literal(dimension),
            centerX, panelY + 11, PANEL_W
        );

        if (list.isEmpty()) {
            graphics.centeredText(
                this.font,
                Component.translatable("screen.eldenringcompass.no_waypoints"),
                centerX,
                startY + 56,
                ThemeChrome.mutedTextColor(style)
            );
        } else {
            int maxPage = Math.max(0, (list.size() - 1) / PAGE_SIZE);
            int startIdx = page * PAGE_SIZE;
            int endIdx = Math.min(list.size(), startIdx + PAGE_SIZE);

            for (int i = startIdx; i < endIdx; i++) {
                Waypoint wp = list.get(i);
                int rowY = startY + (i - startIdx) * ROW_HEIGHT;
                boolean hovered = mouseX >= leftX && mouseX <= leftX + innerW && mouseY >= rowY && mouseY <= rowY + 24;

                graphics.fill(leftX, rowY, leftX + innerW, rowY + 24, ThemeChrome.surfaceFill(style, hovered));
                graphics.outline(leftX, rowY, innerW, 24, ThemeChrome.borderColor(style, hovered));

                float alpha = wp.visible() ? 1.0f : 0.45f;
                if (!FabricIconManager.drawIcon(graphics, wp.iconId(), leftX + 4, rowY + 3, 18, alpha, style.iconColorMode(), wp.color())) {
                    int badgeRgb = wp.resolveBadgeArgb(style.reticleColor());
                    ThemeChrome.drawInitialBadge(graphics, this.font, style, wp.initial(), leftX + 4, rowY + 3, 18, badgeRgb, alpha);
                }

                int nameColor = wp.visible() ? ThemeChrome.titleColor(style) : ThemeChrome.mutedTextColor(style);
                String name = wp.deathWaypoint()
                    ? wp.name() + " Â· " + Component.translatable("badge.eldenringcompass.death").getString()
                    : wp.name();
                String coords = String.format("%d, %d, %d", Math.round(wp.x()), Math.round(wp.y()), Math.round(wp.z()));
                graphics.text(this.font, name, leftX + 27, rowY + 3, nameColor, true);
                graphics.text(this.font, coords, leftX + 27, rowY + 13, ThemeChrome.mutedTextColor(style), false);
            }

            if (maxPage > 0) {
                int footerY = panelY + PANEL_H - 28;
                String pageLabel = (page + 1) + " / " + (maxPage + 1);
                graphics.centeredText(this.font, pageLabel, centerX, footerY - 17, ThemeChrome.labelColor(style));
            }
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
}
