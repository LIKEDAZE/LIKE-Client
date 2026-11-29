package dev.like.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class LikeClient implements ClientModInitializer {
    public static final String MOD_ID = "likeclient";

    private static KeyBinding menuKey;
    private static KeyBinding flyKey;
    private static KeyBinding brightKey;
    private static KeyBinding scanKey;
    private static KeyBinding markKey;

    @Override
    public void onInitializeClient() {
        Config.load();

        menuKey   = register("key.likeclient.menu",   GLFW.GLFW_KEY_RIGHT_SHIFT);
        flyKey    = register("key.likeclient.fly",    GLFW.GLFW_KEY_F);
        brightKey = register("key.likeclient.bright", GLFW.GLFW_KEY_B);
        scanKey   = register("key.likeclient.scan",   GLFW.GLFW_KEY_X);
        markKey   = register("key.likeclient.mark",   GLFW.GLFW_KEY_N);

        ClientTickEvents.END_CLIENT_TICK.register(LikeClient::onTick);

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), Hud::render);

        // Auto-tool: swap to the fastest hotbar tool when you start breaking a block.
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient() && Modules.autoTool && Guard.allowed()) {
                AutoTool.pickBestTool(player, world.getBlockState(pos));
            }
            return ActionResult.PASS;
        });
    }

    private static KeyBinding register(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding(name, InputUtil.Type.KEYSYM, key, KeyBinding.Category.MISC));
    }

    private static void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        boolean allowed = Guard.allowed();
        if (!allowed) {
            if (Modules.anyOn()) Modules.disableAll(client);
            // Swallow key presses so toggles don't queue up.
            while (menuKey.wasPressed() || flyKey.wasPressed() || brightKey.wasPressed() || scanKey.wasPressed() || markKey.wasPressed()) { }
            return;
        }

        while (menuKey.wasPressed())   client.setScreen(new ToggleScreen(client.currentScreen));
        while (flyKey.wasPressed())    Modules.setFly(client, !Modules.fly);
        while (brightKey.wasPressed()) Modules.setFullbright(client, !Modules.fullbright);
        while (scanKey.wasPressed())   Modules.oreScanner = !Modules.oreScanner;
        while (markKey.wasPressed())   toggleLookedAtBlock(client);

        Modules.tick(client);
    }

    /** N: add the block under your crosshair to the block finder list, or remove it if it's already there. */
    private static void toggleLookedAtBlock(MinecraftClient client) {
        if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            client.player.sendMessage(Text.literal("§7[LIKE] Look at a block first."), true);
            return;
        }
        Block block = client.world.getBlockState(hit.getBlockPos()).getBlock();
        String id = Registries.BLOCK.getId(block).toString();
        boolean added = Config.toggleBlock(id);
        client.player.sendMessage(Text.literal(added
                ? "§a[LIKE] Now finding " + block.getName().getString()
                : "§c[LIKE] Stopped finding " + block.getName().getString()), true);
    }
}
