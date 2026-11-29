package dev.like.client.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Drag HUD elements around and toggle them on/off.
 * Dragging polls the mouse button directly so it doesn't depend on
 * Screen mouse-event signatures, which changed in recent versions.
 */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private HudElement dragging;
    private int grabDX, grabDY;
    private boolean mouseWasDown;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("LIKE Client - HUD Editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 120, h = 18, x = this.width / 2 - w / 2;
        int y = this.height / 2 - (HudElement.values().length * 20 + 60) / 2;
        for (HudElement e : HudElement.values()) {
            final HudElement el = e;
            addDrawableChild(ButtonWidget.builder(label(el), b -> {
                HudConfig.Entry en = HudConfig.get(el);
                en.enabled = !en.enabled;
                HudConfig.save();
                b.setMessage(label(el));
            }).dimensions(x, y, w, h).build());
            y += 20;
        }
        addDrawableChild(ButtonWidget.builder(bgLabel(), b -> {
            HudConfig.background = !HudConfig.background;
            HudConfig.save();
            b.setMessage(bgLabel());
        }).dimensions(x, y + 4, w, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset layout"), b -> HudConfig.reset())
                .dimensions(x, y + 24, w, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(x, y + 44, w, h).build());
    }

    private static Text label(HudElement e) {
        return Text.literal(e.label + ": " + (HudConfig.get(e).enabled ? "§aON" : "§cOFF"));
    }

    private static Text bgLabel() {
        return Text.literal("Background: " + (HudConfig.background ? "§aON" : "§cOFF"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        handleDrag(ctx, mouseX, mouseY);

        // Draw every enabled element with an outline so you can see what to grab.
        if (this.client != null) { // also works from the title screen (no player)
            for (HudElement e : HudElement.values()) {
                if (!HudConfig.get(e).enabled) continue;
                int[] r = LikeHud.screenPos(ctx, e);
                LikeHud.draw(ctx, this.client, e, r[0], r[1], true);
                boolean hot = e == dragging || inside(mouseX, mouseY, r);
                int c = hot ? HudConfig.accentColor : 0x80FFFFFF;
                ctx.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1], c);
                ctx.fill(r[0] - 1, r[1] + r[3], r[0] + r[2] + 1, r[1] + r[3] + 1, c);
                ctx.fill(r[0] - 1, r[1], r[0], r[1] + r[3], c);
                ctx.fill(r[0] + r[2], r[1], r[0] + r[2] + 1, r[1] + r[3], c);
            }
        }

        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 8, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Drag HUD pieces to move them. Buttons turn them on/off."),
                this.width / 2, 20, 0xFFAAAAAA);
    }

    private void handleDrag(DrawContext ctx, int mx, int my) {
        if (this.client == null) return;
        boolean down = GLFW.glfwGetMouseButton(this.client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        if (down && !mouseWasDown && this.hoveredElement(mx, my).isEmpty()) {
            // Topmost element under the mouse (last drawn wins).
            HudElement hit = null;
            int[] hitRect = null;
            for (HudElement e : HudElement.values()) {
                if (!HudConfig.get(e).enabled) continue;
                int[] r = LikeHud.screenPos(ctx, e);
                if (inside(mx, my, r)) { hit = e; hitRect = r; }
            }
            if (hit != null) {
                dragging = hit;
                grabDX = mx - hitRect[0];
                grabDY = my - hitRect[1];
            }
        }

        if (down && dragging != null) {
            HudConfig.Entry en = HudConfig.get(dragging);
            int[] r = LikeHud.screenPos(ctx, dragging);
            int nx = Math.max(0, Math.min(this.width - r[2], mx - grabDX));
            int ny = Math.max(0, Math.min(this.height - r[3], my - grabDY));
            // Anchor to the right edge if the element sits on the right half, so it stays put when resizing.
            // Elements on the right half are stored as a distance from the right edge (negative x),
            // so they stay against that edge when the window is resized.
            en.x = (nx + r[2] / 2 > this.width / 2) ? -((this.width - (nx + r[2])) + 1) : nx;
            en.y = ny;
        }

        if (!down && mouseWasDown && dragging != null) {
            dragging = null;
            HudConfig.save();
        }
        mouseWasDown = down;
    }

    private static boolean inside(int mx, int my, int[] r) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    @Override
    public void close() {
        HudConfig.save();
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
