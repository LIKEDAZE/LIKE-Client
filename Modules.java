package dev.like.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.UUID;

/** Holds toggle state and applies each module every tick. */
public final class Modules {
    public static boolean fly = false;
    public static boolean fullbright = false;
    public static boolean oreScanner = false;
    public static boolean autoTool = false;
    public static boolean tracers = false;

    private static int tickCounter = 0;

    private Modules() {}

    public static boolean anyOn() {
        return fly || fullbright || oreScanner || autoTool;
    }

    public static void disableAll(MinecraftClient client) {
        setFly(client, false);
        setFullbright(client, false);
        oreScanner = false;
        autoTool = false;
        tracers = false;
        OreScanner.clear();
    }

    public static void tick(MinecraftClient client) {
        tickCounter++;

        // Re-apply every second: dying or switching game mode resets abilities/effects.
        if (tickCounter % 20 == 0) {
            if (fly) applyFly(client, true);
            if (fullbright) applyNightVision(client.player);
        }

        if (oreScanner) {
            if (tickCounter % 20 == 0) OreScanner.scan(client);
        } else {
            OreScanner.clear();
        }
    }

    // ---- Fly -------------------------------------------------------------

    public static void setFly(MinecraftClient client, boolean on) {
        fly = on;
        applyFly(client, on);
    }

    private static void applyFly(MinecraftClient client, boolean on) {
        ClientPlayerEntity player = client.player;
        if (player == null) return;

        boolean keepVanillaFlight = player.isCreative() || player.isSpectator();
        PlayerAbilities abilities = player.getAbilities();
        abilities.allowFlying = on || keepVanillaFlight;
        if (!abilities.allowFlying) abilities.flying = false;

        // In singleplayer, also grant flight on the built-in server so you aren't pulled back down.
        // On your own multiplayer server, set allow-flight=true in server.properties.
        IntegratedServer server = client.getServer();
        if (server != null) {
            UUID id = player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity sp = server.getPlayerManager().getPlayer(id);
                if (sp == null) return;
                boolean vanilla = sp.isCreative() || sp.isSpectator();
                sp.getAbilities().allowFlying = on || vanilla;
                if (!sp.getAbilities().allowFlying) sp.getAbilities().flying = false;
                sp.sendAbilitiesUpdate();
            });
        }
    }

    // ---- Fullbright ------------------------------------------------------

    public static void setFullbright(MinecraftClient client, boolean on) {
        fullbright = on;
        if (client.player == null) return;
        if (on) {
            applyNightVision(client.player);
        } else {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    private static void applyNightVision(ClientPlayerEntity player) {
        if (player == null) return;
        // Client-side only effect; long duration so it never hits the flicker phase.
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 20 * 60 * 10, 0, false, false, false));
    }
}
