package dev.like.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.BlockPos;

/** Top-left overlay: active modules and ore scanner results. */
public final class Hud {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREEN = 0xFF55FF55;
    private static final int GRAY  = 0xFFAAAAAA;

    private Hud() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        if (client.getDebugHud().shouldShowDebugHud()) return;

        TextRenderer tr = client.textRenderer;
        int x = 4, y = 4, line = tr.fontHeight + 2;

        if (!Guard.allowed()) return; // stay invisible where the mod is locked

        StringBuilder active = new StringBuilder();
        if (Modules.fly) active.append("Fly  ");
        if (Modules.fullbright) active.append("Bright  ");
        if (Modules.oreScanner) active.append("Finder  ");
        if (Modules.autoTool) active.append("AutoTool  ");
        if (Modules.tracers) active.append("Tracers  ");
        if (active.isEmpty()) return;

        ctx.drawTextWithShadow(tr, "LIKE Client", x, y, GREEN);
        y += line;
        ctx.drawTextWithShadow(tr, active.toString().trim(), x, y, WHITE);
        y += line;

        if (Modules.oreScanner) {
            if (OreScanner.results().isEmpty()) {
                ctx.drawTextWithShadow(tr, (Config.blocks.isEmpty() ? "No blocks chosen (menu or N)" : "Nothing within " + Config.scanRadius + " blocks"), x, y, GRAY);
            } else {
                for (OreScanner.Hit h : OreScanner.results()) {
                    BlockPos p = h.pos();
                    String s = String.format("%s  %.0fm  (%d, %d, %d)", h.name(), h.distance(), p.getX(), p.getY(), p.getZ());
                    ctx.drawTextWithShadow(tr, s, x, y, h.color());
                    y += line;
                }
            }
        }
    }
}
