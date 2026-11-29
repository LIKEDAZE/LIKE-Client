package dev.like.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Draws a line from the crosshair to every block the block finder found.
 * Works by projecting each block's position onto the screen with the camera's
 * yaw/pitch/FOV and drawing on the HUD, so it doesn't rely on the world renderer
 * (which changed a lot in 1.21.11). Targets behind you get a line to the screen edge.
 */
public final class Tracers {
    private Tracers() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden) return;
        if (!Modules.tracers || !Modules.oreScanner || !Guard.allowed()) return;
        if (!client.options.getPerspective().isFirstPerson()) return;
        if (OreScanner.results().isEmpty()) return;

        float td = tickCounter.getTickProgress(true);
        Vec3d feet = player.getLerpedPos(td);
        double ex = feet.x, ey = feet.y + player.getStandingEyeHeight(), ez = feet.z;
        double yaw = Math.toRadians(player.getYaw(td));
        double pitch = Math.toRadians(player.getPitch(td));
        double sinY = Math.sin(yaw), cosY = Math.cos(yaw);
        double sinP = Math.sin(pitch), cosP = Math.cos(pitch);

        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        double cx = w / 2.0, cy = h / 2.0;
        double focal = (h / 2.0) / Math.tan(Math.toRadians(client.options.getFov().getValue()) / 2.0);

        for (OreScanner.Hit hit : OreScanner.results()) {
            BlockPos b = hit.pos();
            double dx = b.getX() + 0.5 - ex, dy = b.getY() + 0.5 - ey, dz = b.getZ() + 0.5 - ez;

            // World -> camera space.
            double x1 = dx * cosY + dz * sinY;
            double z1 = -dx * sinY + dz * cosY;
            double right = -x1;
            double forward = z1 * cosP - dy * sinP;
            double up = z1 * sinP + dy * cosP;

            double sx, sy;
            if (forward > 0.05) {
                sx = cx + right / forward * focal;
                sy = cy - up / forward * focal;
            } else {
                // Behind the camera: point toward the nearest screen edge in that direction.
                double len = Math.max(1e-6, Math.hypot(right, up));
                double scale = Math.max(w, h);
                sx = cx + right / len * scale;
                sy = cy - up / len * scale;
            }
            line(ctx, (int) cx, (int) cy, clamp((int) sx, 0, w - 1), clamp((int) sy, 0, h - 1), hit.color());
        }
    }

    /** Bresenham line made of 1px fills (DrawContext has no line primitive). */
    private static void line(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        int steps = 0;
        while (steps++ < 4000) {
            ctx.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
