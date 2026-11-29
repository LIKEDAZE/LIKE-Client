package dev.like.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

import java.util.Locale;

/** Decides whether the mod is allowed to run in the current world. */
public final class Guard {
    private Guard() {}

    public static boolean allowed() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.isInSingleplayer()) return true;

        ServerInfo info = client.getCurrentServerEntry();
        if (info == null || info.address == null) return false;

        String addr = info.address.trim().toLowerCase(Locale.ROOT);
        if (Config.allowedServers.contains(addr)) return true;

        // Also accept a match on the host alone (e.g. "myserver.net" matches "myserver.net:25565").
        int colon = addr.lastIndexOf(':');
        return colon > 0 && Config.allowedServers.contains(addr.substring(0, colon));
    }
}
