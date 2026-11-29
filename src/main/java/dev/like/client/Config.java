package dev.like.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/**
 * config/likeclient.properties
 *  - allowed_servers: multiplayer servers the mod may run on (singleplayer always works)
 *  - scan_radius:     how far the block finder looks (4-32)
 *  - blocks:          block IDs the block finder looks for, e.g. minecraft:diamond_ore
 */
public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("likeclient.properties");

    public static final Set<String> allowedServers = new LinkedHashSet<>();
    public static final Set<String> blocks = new LinkedHashSet<>();
    public static int scanRadius = 16;

    private static final String DEFAULT_BLOCKS = String.join(",",
            "minecraft:ancient_debris",
            "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore",
            "minecraft:emerald_ore", "minecraft:deepslate_emerald_ore",
            "minecraft:gold_ore", "minecraft:deepslate_gold_ore",
            "minecraft:iron_ore", "minecraft:deepslate_iron_ore");

    private Config() {}

    public static void load() {
        Properties p = new Properties();
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) {
                p.load(r);
            } catch (IOException e) {
                System.err.println("[likeclient] Could not read config: " + e);
            }
        }

        allowedServers.clear();
        split(p.getProperty("allowed_servers", "localhost,127.0.0.1"), allowedServers);

        blocks.clear();
        split(p.getProperty("blocks", DEFAULT_BLOCKS), blocks);

        try {
            scanRadius = Math.max(4, Math.min(32, Integer.parseInt(p.getProperty("scan_radius", "16").trim())));
        } catch (NumberFormatException e) {
            scanRadius = 16;
        }

        save(); // writes defaults on first run, normalises the file otherwise
        OreScanner.rebuild();
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("allowed_servers", String.join(",", allowedServers));
        p.setProperty("scan_radius", Integer.toString(scanRadius));
        p.setProperty("blocks", String.join(",", blocks));
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "LIKE Client. Only add servers you own or have permission to use mods on.");
        } catch (IOException e) {
            System.err.println("[likeclient] Could not save config: " + e);
        }
    }

    /** Adds the block if missing, removes it if present. Returns true if it is now in the list. */
    public static boolean toggleBlock(String id) {
        boolean nowOn;
        if (blocks.remove(id)) {
            nowOn = false;
        } else {
            blocks.add(id);
            nowOn = true;
        }
        save();
        OreScanner.rebuild();
        return nowOn;
    }

    private static void split(String raw, Set<String> into) {
        for (String s : raw.split(",")) {
            String t = s.trim().toLowerCase(Locale.ROOT);
            if (!t.isEmpty()) into.add(t);
        }
    }
}
