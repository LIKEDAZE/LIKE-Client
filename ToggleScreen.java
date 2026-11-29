package dev.like.client;

import dev.like.client.hud.HudEditorScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Right Shift menu: a custom dark panel with an accent header, toggle switches
 * and link rows. Clicks are read by polling the mouse button so this doesn't
 * depend on Screen mouse-event signatures, which changed in recent versions.
 */
public class ToggleScreen extends Screen {
    private static final int ACCENT = 0xFFFF8A3D;
    private static final int ACCENT_DARK = 0xFFC85A14;
    private static final int PANEL = 0xF0151A24;
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int SUB = 0xFF8C96A8;
    private static final int OFF = 0xFF3A4252;

    private record Row(String name, String desc, BooleanSupplier state, Runnable action, boolean isLink) {}

    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private boolean mouseWasDown = true; // ignore the click that might still be held when opening
    private long openedAt;

    private static final int W = 270, HEADER = 34, ROW_H = 26, SECTION = 14, FOOTER = 22;

    public ToggleScreen(Screen parent) {
        super(Text.literal("LIKE Client"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        rows.clear();
        rows.add(new Row("Fly", "Fly in survival", () -> Modules.fly,
                () -> Modules.setFly(client, !Modules.fly), false));
        rows.add(new Row("Fullbright", "See in the dark", () -> Modules.fullbright,
                () -> Modules.setFullbright(client, !Modules.fullbright), false));
        rows.add(new Row("Block Finder", "List nearest chosen blocks", () -> Modules.oreScanner,
                () -> Modules.oreScanner = !Modules.oreScanner, false));
        rows.add(new Row("Tracers", "Lines to found blocks", () -> Modules.tracers,
                () -> Modules.tracers = !Modules.tracers, false));
        rows.add(new Row("Auto Tool", "Swap to the best tool", () -> Modules.autoTool,
                () -> Modules.autoTool = !Modules.autoTool, false));
        rows.add(new Row("Choose blocks", "What the finder looks for", () -> false,
                () -> client.setScreen(new BlockListScreen(this)), true));
        rows.add(new Row("HUD editor", "Move FPS, CPS, keystrokes...", () -> false,
                () -> client.setScreen(new HudEditorScreen(this)), true));
    }

    private int panelHeight() {
        return HEADER + SECTION + 5 * ROW_H + SECTION + 2 * ROW_H + FOOTER;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        // Slide/fade in.
        float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / 180f);
        float ease = 1f - (1f - t) * (1f - t);
        int px = (this.width - W) / 2;
        int py = (this.height - panelHeight()) / 2 + (int) ((1f - ease) * 12);
        boolean allowed = Guard.allowed();

        // Shadow + panel.
        ctx.fill(px + 3, py + 4, px + W + 3, py + panelHeight() + 4, 0x60000000);
        ctx.fill(px, py, px + W, py + panelHeight(), PANEL);

        // Header with gradient and logo.
        ctx.fillGradient(px, py, px + W, py + HEADER, ACCENT, ACCENT_DARK);
        ctx.fill(px, py + HEADER, px + W, py + HEADER + 1, 0x40000000);
        ctx.drawTextWithShadow(textRenderer, "LIKE", px + 12, py + 9, 0xFF1A0E05);
        ctx.drawTextWithShadow(textRenderer, "Client", px + 12 + textRenderer.getWidth("LIKE "), py + 9, TEXT);
        ctx.drawText(textRenderer, "Esc to close", px + 12, py + 21, 0xC0FFFFFF, false);
        String ver = "v1.0";
        ctx.drawText(textRenderer, ver, px + W - 12 - textRenderer.getWidth(ver), py + 13, 0xC0FFFFFF, false);

        int y = py + HEADER + 4;
        boolean down = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean clicked = down && !mouseWasDown;
        mouseWasDown = down;

        for (int i = 0; i < rows.size(); i++) {
            if (i == 0) { section(ctx, px, y, "MODULES"); y += SECTION; }
            if (i == 5) { y += 2; section(ctx, px, y, "SETTINGS"); y += SECTION; }

            Row r = rows.get(i);
            boolean locked = !allowed && !r.isLink();
            boolean hover = mouseX >= px + 6 && mouseX < px + W - 6 && mouseY >= y && mouseY < y + ROW_H - 2;
            if (hover && !locked) ctx.fill(px + 6, y, px + W - 6, y + ROW_H - 2, ROW_HOVER);

            int nameColor = locked ? SUB : TEXT;
            ctx.drawTextWithShadow(textRenderer, r.name(), px + 14, y + 4, nameColor);
            ctx.drawText(textRenderer, r.desc(), px + 14, y + 14, SUB, false);

            if (r.isLink()) {
                ctx.drawTextWithShadow(textRenderer, "›", px + W - 20, y + 8, hover ? ACCENT : SUB);
            } else {
                drawSwitch(ctx, px + W - 40, y + 7, r.state().getAsBoolean() && !locked, locked);
            }

            if (clicked && hover && !locked) {
                client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                r.action().run();
                if (r.isLink()) return; // screen changed
            }
            y += ROW_H;
        }

        // Footer.
        int fy = py + panelHeight() - FOOTER;
        ctx.fill(px, fy, px + W, fy + 1, 0x20FFFFFF);
        String foot = allowed ? "§aActive§r  ·  singleplayer / allowed server" : "§cLocked§r  ·  modules only work on your own worlds";
        ctx.drawText(textRenderer, Text.literal(foot), px + 12, fy + 7, SUB, false);
    }

    private void section(DrawContext ctx, int px, int y, String label) {
        ctx.drawText(textRenderer, label, px + 14, y + 3, ACCENT, false);
        int lx = px + 18 + textRenderer.getWidth(label);
        ctx.fill(lx, y + 7, px + W - 14, y + 8, 0x30FFFFFF);
    }

    /** Pill-shaped on/off switch. */
    private static void drawSwitch(DrawContext ctx, int x, int y, boolean on, boolean locked) {
        int w = 26, h = 12;
        int track = locked ? 0xFF2A303C : on ? ACCENT : OFF;
        ctx.fill(x + 1, y, x + w - 1, y + h, track);
        ctx.fill(x, y + 1, x + w, y + h - 1, track);
        int kx = on ? x + w - h + 1 : x + 1;
        int knob = locked ? 0xFF59606E : TEXT;
        ctx.fill(kx + 1, y + 1, kx + h - 3, y + h - 1, knob);
        ctx.fill(kx, y + 2, kx + h - 2, y + h - 2, knob);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
