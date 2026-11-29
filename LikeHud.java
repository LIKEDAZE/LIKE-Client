package dev.like.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Lunar-style HUD: draws each enabled element at its saved position. */
public final class LikeHud {
    private static final int TEXT = 0xFFFFFFFF;
    private static final int BG = 0x90000000;
    private static final int PAD = 3;

    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;

    private LikeHud() {}

    /** HUD callback. */
    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        if (client.getDebugHud().shouldShowDebugHud()) return;
        if (client.currentScreen instanceof HudEditorScreen) return; // editor draws its own copy
        trackClicks(client);
        for (HudElement e : HudElement.values()) {
            HudConfig.Entry en = HudConfig.get(e);
            if (!en.enabled) continue;
            int[] pos = screenPos(ctx, e);
            draw(ctx, client, e, pos[0], pos[1], true);
        }
    }

    /** Converts the stored position (negative X = from the right) into screen pixels, clamped on screen. */
    public static int[] screenPos(DrawContext ctx, HudElement e) {
        MinecraftClient client = MinecraftClient.getInstance();
        HudConfig.Entry en = HudConfig.get(e);
        int[] size = draw(ctx, client, e, 0, 0, false);
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int x = en.x < 0 ? sw - size[0] - (-en.x - 1) : en.x; // negative = distance from right edge
        int y = en.y;
        x = Math.max(0, Math.min(sw - size[0], x));
        y = Math.max(0, Math.min(sh - size[1], y));
        return new int[]{x, y, size[0], size[1]};
    }

    /** Draws one element (or only measures it when draw == false). Returns {width, height}. */
    public static int[] draw(DrawContext ctx, MinecraftClient client, HudElement e, int x, int y, boolean draw) {
        TextRenderer tr = client.textRenderer;
        PlayerEntity p = client.player;
        return switch (e) {
            case FPS -> box(ctx, tr, x, y, client.getCurrentFps() + " FPS", draw);
            case CPS -> box(ctx, tr, x, y, cps(leftClicks) + " | " + cps(rightClicks) + " CPS", draw);
            case PING -> box(ctx, tr, x, y, ping(client) + " ms", draw);
            case COORDS -> p == null ? box(ctx, tr, x, y, "X 0  Y 0  Z 0", draw)
                    : box(ctx, tr, x, y, String.format("X %d  Y %d  Z %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()), draw);
            case DIRECTION -> box(ctx, tr, x, y, p == null ? "Facing North" : "Facing " + cap(p.getHorizontalFacing().asString()), draw);
            case KEYSTROKES -> keystrokes(ctx, client, x, y, draw);
            case ARMOR -> armor(ctx, client, x, y, draw);
            case POTIONS -> potions(ctx, client, x, y, draw);
        };
    }

    // ---- pieces -----------------------------------------------------------

    private static int[] box(DrawContext ctx, TextRenderer tr, int x, int y, String text, boolean draw) {
        int w = tr.getWidth(text) + PAD * 2, h = tr.fontHeight + PAD * 2 - 1;
        if (draw) {
            if (HudConfig.background) ctx.fill(x, y, x + w, y + h, BG);
            ctx.drawTextWithShadow(tr, text, x + PAD, y + PAD, TEXT);
        }
        return new int[]{w, h};
    }

    private static int[] keystrokes(DrawContext ctx, MinecraftClient c, int x, int y, boolean draw) {
        int k = 20, g = 2;
        int w = k * 3 + g * 2;
        int h = k * 2 + g + 14 + g;
        if (!draw) return new int[]{w, h};
        TextRenderer tr = c.textRenderer;
        key(ctx, tr, x + k + g, y, k, k, "W", c.options.forwardKey);
        key(ctx, tr, x, y + k + g, k, k, "A", c.options.leftKey);
        key(ctx, tr, x + k + g, y + k + g, k, k, "S", c.options.backKey);
        key(ctx, tr, x + (k + g) * 2, y + k + g, k, k, "D", c.options.rightKey);
        int by = y + (k + g) * 2;
        int half = (w - g) / 2;
        key(ctx, tr, x, by, half, 14, "LMB", c.options.attackKey);
        key(ctx, tr, x + half + g, by, w - half - g, 14, "RMB", c.options.useKey);
        return new int[]{w, h};
    }

    private static void key(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, KeyBinding kb) {
        boolean down = kb.isPressed();
        ctx.fill(x, y, x + w, y + h, down ? 0xD0FFFFFF : BG);
        int color = down ? 0xFF000000 : TEXT;
        ctx.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, color, !down);
    }

    private static int[] armor(DrawContext ctx, MinecraftClient c, int x, int y, boolean draw) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        int w = 20, h = slots.length * 18;
        if (!draw || c.player == null) return new int[]{w, h};
        TextRenderer tr = c.textRenderer;
        int yy = y;
        for (EquipmentSlot s : slots) {
            ItemStack st = c.player.getEquippedStack(s);
            if (!st.isEmpty()) {
                ctx.drawItem(st, x + 2, yy + 1);
                ctx.drawStackOverlay(tr, st, x + 2, yy + 1);
            }
            yy += 18;
        }
        return new int[]{w, h};
    }

    private static int[] potions(DrawContext ctx, MinecraftClient c, int x, int y, boolean draw) {
        TextRenderer tr = c.textRenderer;
        List<String> lines = new ArrayList<>();
        if (c.player != null) {
            for (StatusEffectInstance fx : c.player.getStatusEffects()) {
                String name = fx.getEffectType().value().getName().getString();
                if (fx.getAmplifier() > 0) name += " " + roman(fx.getAmplifier() + 1);
                lines.add(name + "  " + time(fx));
            }
        }
        if (lines.isEmpty()) {
            // Show a placeholder in the editor so it can still be dragged.
            if (c.currentScreen instanceof HudEditorScreen) lines.add("Speed II  1:30");
            else return new int[]{90, 12};
        }
        int w = 0;
        for (String s : lines) w = Math.max(w, tr.getWidth(s));
        w += PAD * 2;
        int h = lines.size() * (tr.fontHeight + 2) + PAD * 2 - 2;
        if (draw) {
            if (HudConfig.background) ctx.fill(x, y, x + w, y + h, BG);
            int yy = y + PAD;
            for (String s : lines) {
                ctx.drawTextWithShadow(tr, s, x + PAD, yy, TEXT);
                yy += tr.fontHeight + 2;
            }
        }
        return new int[]{w, h};
    }

    // ---- helpers ----------------------------------------------------------

    private static void trackClicks(MinecraftClient c) {
        long now = System.currentTimeMillis();
        boolean l = c.options.attackKey.isPressed(), r = c.options.useKey.isPressed();
        if (l && !wasLeft) leftClicks.addLast(now);
        if (r && !wasRight) rightClicks.addLast(now);
        wasLeft = l;
        wasRight = r;
    }

    private static int cps(Deque<Long> q) {
        long cutoff = System.currentTimeMillis() - 1000;
        while (!q.isEmpty() && q.peekFirst() < cutoff) q.pollFirst();
        return q.size();
    }

    private static int ping(MinecraftClient c) {
        if (c.player == null || c.getNetworkHandler() == null) return 0;
        PlayerListEntry e = c.getNetworkHandler().getPlayerListEntry(c.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }

    private static String time(StatusEffectInstance fx) {
        if (fx.isInfinite()) return "∞";
        int s = fx.getDuration() / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n < r.length ? r[n] : Integer.toString(n);
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
