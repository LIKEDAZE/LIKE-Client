package dev.like.client;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

/** Switches to the hotbar slot that mines the targeted block fastest. */
public final class AutoTool {
    private AutoTool() {}

    public static void pickBestTool(PlayerEntity player, BlockState state) {
        if (state.isAir()) return;
        PlayerInventory inv = player.getInventory();

        int current = inv.getSelectedSlot();
        int best = current;
        float bestSpeed = speed(inv.getStack(current), state);

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inv.getStack(slot);
            float s = speed(stack, state);
            // Don't swap to a tool that's about to break.
            if (stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() <= 2) continue;
            if (s > bestSpeed) {
                bestSpeed = s;
                best = slot;
            }
        }

        if (best != current) inv.setSelectedSlot(best);
    }

    private static float speed(ItemStack stack, BlockState state) {
        return stack.isEmpty() ? 1.0f : stack.getMiningSpeedMultiplier(state);
    }
}
