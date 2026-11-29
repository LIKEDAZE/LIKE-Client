package com.example.basesensor;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;

/**
 * Minecraft version of the sensor project:
 *  - "Light sensor"  -> counts artificial light sources
 *  - "Sound sensor"  -> counts noise sources (note blocks, jukeboxes, lit furnaces, pistons, villagers...)
 *  - Thresholds      -> if BOTH are exceeded, a base is "detected"
 *  - Communication   -> action-bar alert + ping, or full readout on right-click
 */
public class BaseScannerItem extends Item {
    // ---- Tunables (the "thresholds" from the original prompt) ----
    private static final int RADIUS_XZ = 24;
    private static final int RADIUS_Y = 12;
    private static final int LIGHT_THRESHOLD = 8;   // artificial light sources needed
    private static final int SOUND_THRESHOLD = 2;   // noise points needed
    private static final int MIN_LIGHT_LEVEL = 10;  // block luminance that counts as a light source

    public BaseScannerItem(Settings settings) {
        super(settings);
    }

    /** Result of one scan. */
    private record Scan(int light, int sound, boolean detected, double cx, double cy, double cz) {}

    // ---- Sensors ----
    private static boolean isNaturalLight(BlockState s) {
        return s.isOf(Blocks.LAVA) || s.isOf(Blocks.FIRE) || s.isOf(Blocks.SOUL_FIRE)
                || s.isOf(Blocks.MAGMA_BLOCK) || !s.getFluidState().isEmpty();
    }

    private static int soundValue(BlockState s) {
        if (s.isOf(Blocks.NOTE_BLOCK) || s.isOf(Blocks.JUKEBOX) || s.isOf(Blocks.BELL)) return 1;
        if (s.isOf(Blocks.PISTON) || s.isOf(Blocks.STICKY_PISTON) || s.isOf(Blocks.DISPENSER)
                || s.isOf(Blocks.DROPPER) || s.isOf(Blocks.OBSERVER)) return 1;
        if ((s.isOf(Blocks.FURNACE) || s.isOf(Blocks.BLAST_FURNACE) || s.isOf(Blocks.SMOKER))
                && s.contains(Properties.LIT) && s.get(Properties.LIT)) return 1;
        return 0;
    }

    private static Scan scan(World world, BlockPos origin) {
        int light = 0, sound = 0;
        double sx = 0, sy = 0, sz = 0;
        int hits = 0;
        BlockPos.Mutable p = new BlockPos.Mutable();

        for (int x = -RADIUS_XZ; x <= RADIUS_XZ; x++) {
            for (int z = -RADIUS_XZ; z <= RADIUS_XZ; z++) {
                int cx = (origin.getX() + x) >> 4, cz = (origin.getZ() + z) >> 4;
                if (!world.getChunkManager().isChunkLoaded(cx, cz)) continue;
                for (int y = -RADIUS_Y; y <= RADIUS_Y; y++) {
                    p.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    BlockState s = world.getBlockState(p);
                    if (s.isAir()) continue;

                    boolean isLight = s.getLuminance() >= MIN_LIGHT_LEVEL && !isNaturalLight(s);
                    int snd = soundValue(s);
                    if (isLight) light++;
                    sound += snd;
                    if (isLight || snd > 0) {
                        sx += p.getX(); sy += p.getY(); sz += p.getZ();
                        hits++;
                    }
                }
            }
        }

        // Villagers are noisy and strongly suggest a settlement/base.
        Box box = new Box(origin).expand(RADIUS_XZ, RADIUS_Y, RADIUS_XZ);
        List<VillagerEntity> villagers = world.getEntitiesByClass(VillagerEntity.class, box, e -> true);
        for (VillagerEntity v : villagers) {
            sound += 1;
            sx += v.getX(); sy += v.getY(); sz += v.getZ();
            hits++;
        }

        boolean detected = light >= LIGHT_THRESHOLD && sound >= SOUND_THRESHOLD && hits > 0;
        return new Scan(light, sound, detected,
                hits > 0 ? sx / hits : origin.getX(),
                hits > 0 ? sy / hits : origin.getY(),
                hits > 0 ? sz / hits : origin.getZ());
    }

    // ---- Helpers ----
    private static String compass(double dx, double dz) {
        // Minecraft: -Z is north, +X is east
        double deg = Math.toDegrees(Math.atan2(dx, -dz));
        if (deg < 0) deg += 360;
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        return names[(int) Math.round(deg / 45.0) % 8];
    }

    private static String describe(Scan r, PlayerEntity player) {
        double dx = r.cx() - player.getX(), dz = r.cz() - player.getZ();
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        return compass(dx, dz) + ", ~" + dist + " blocks";
    }

    // ---- Automatic alerts while held ----
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient || !selected || !(entity instanceof PlayerEntity player)) return;
        if (world.getTime() % 20 != 0) return; // once per second

        Scan r = scan(world, player.getBlockPos());
        if (r.detected()) {
            player.sendMessage(Text.literal("Base detected: " + describe(r, player))
                    .formatted(Formatting.GOLD), true);
            if (world.getTime() % 100 == 0) {
                world.playSound(null, player.getBlockPos(),
                        SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 0.8f, 1.5f);
            }
        } else {
            player.sendMessage(Text.literal("Scanning... light " + r.light() + "/" + LIGHT_THRESHOLD
                    + "  sound " + r.sound() + "/" + SOUND_THRESHOLD).formatted(Formatting.GRAY), true);
        }
    }

    // ---- Manual full readout ----
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!world.isClient) {
            Scan r = scan(world, player.getBlockPos());
            player.sendMessage(Text.literal("--- Base Scanner ---").formatted(Formatting.AQUA), false);
            player.sendMessage(Text.literal("Light sources: " + r.light() + " (need " + LIGHT_THRESHOLD + ")"), false);
            player.sendMessage(Text.literal("Sound sources: " + r.sound() + " (need " + SOUND_THRESHOLD + ")"), false);
            player.sendMessage(r.detected()
                    ? Text.literal("BASE DETECTED: " + describe(r, player)).formatted(Formatting.GOLD)
                    : Text.literal("No base detected.").formatted(Formatting.GRAY), false);
            player.getItemCooldownManager().set(this, 20);
        }
        return TypedActionResult.success(stack, world.isClient);
    }
}
