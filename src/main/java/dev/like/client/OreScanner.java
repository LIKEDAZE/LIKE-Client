package dev.like.client;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block finder: for every block in Config.blocks, finds the nearest one within
 * scan_radius and lists it on the HUD with distance and coordinates.
 */
public final class OreScanner {
    public record Hit(String name, int color, BlockPos pos, double distance) {}

    /** Block -> display name, in the order the player listed them. */
    private static final Map<Block, String> TARGETS = new LinkedHashMap<>();
    private static final Map<Block, Integer> COLORS = new HashMap<>();
    private static List<Hit> results = List.of();

    private OreScanner() {}

    public static List<Hit> results() {
        return results;
    }

    public static void clear() {
        if (!results.isEmpty()) results = List.of();
    }

    /** Re-reads Config.blocks. Unknown IDs are skipped. */
    public static void rebuild() {
        TARGETS.clear();
        COLORS.clear();
        for (String raw : Config.blocks) {
            Identifier id = Identifier.tryParse(raw);
            if (id == null || !Registries.BLOCK.containsId(id)) continue;
            Block block = Registries.BLOCK.get(id);
            TARGETS.put(block, block.getName().getString());
            int map = block.getDefaultMapColor().color;
            COLORS.put(block, map == 0 ? 0xFFFFFFFF : (0xFF000000 | map));
        }
        clear();
    }

    public static boolean isValidBlockId(String raw) {
        Identifier id = Identifier.tryParse(raw);
        return id != null && Registries.BLOCK.containsId(id);
    }

    public static void scan(MinecraftClient client) {
        if (client.player == null || client.world == null || TARGETS.isEmpty()) {
            clear();
            return;
        }
        World world = client.world;
        BlockPos center = client.player.getBlockPos();
        int r = Config.scanRadius;

        Map<Block, Hit> nearest = new HashMap<>();
        BlockPos.Mutable p = new BlockPos.Mutable();
        int minY = world.getBottomY();
        int maxY = world.getTopYInclusive();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -r; dy <= r; dy++) {
                    int y = center.getY() + dy;
                    if (y < minY || y > maxY) continue;
                    p.set(center.getX() + dx, y, center.getZ() + dz);
                    Block block = world.getBlockState(p).getBlock();
                    String name = TARGETS.get(block);
                    if (name == null) continue;
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    Hit prev = nearest.get(block);
                    if (prev == null || dist < prev.distance()) {
                        nearest.put(block, new Hit(name, COLORS.get(block), p.toImmutable(), dist));
                    }
                }
            }
        }

        List<Hit> out = new ArrayList<>();
        for (Block b : TARGETS.keySet()) {
            Hit h = nearest.get(b);
            if (h != null) out.add(h);
        }
        results = out;
    }
}
