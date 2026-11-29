package dev.like.client.hud;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Saves which HUD elements are on and where they sit (config/likeclient-hud.properties). */
public final class HudConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("likeclient-hud.properties");

    public static final class Entry {
        public boolean enabled;
        public int x, y;
        Entry(boolean enabled, int x, int y) { this.enabled = enabled; this.x = x; this.y = y; }
    }

    private static final Map<HudElement, Entry> ENTRIES = new EnumMap<>(HudElement.class);
    public static int accentColor = 0xFFFF8A3D;
    public static boolean background = true;

    private HudConfig() {}

    public static Entry get(HudElement e) {
        return ENTRIES.computeIfAbsent(e, k -> new Entry(k.defaultOn, k.defaultX, k.defaultY));
    }

    public static void load() {
        Properties p = new Properties();
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) { p.load(r); }
            catch (IOException e) { System.err.println("[likeclient] HUD config read failed: " + e); }
        }
        for (HudElement e : HudElement.values()) {
            String k = e.name().toLowerCase();
            ENTRIES.put(e, new Entry(
                    Boolean.parseBoolean(p.getProperty(k + ".enabled", Boolean.toString(e.defaultOn))),
                    parse(p.getProperty(k + ".x"), e.defaultX),
                    parse(p.getProperty(k + ".y"), e.defaultY)));
        }
        background = Boolean.parseBoolean(p.getProperty("background", "true"));
        save();
    }

    public static void save() {
        Properties p = new Properties();
        for (HudElement e : HudElement.values()) {
            Entry en = get(e);
            String k = e.name().toLowerCase();
            p.setProperty(k + ".enabled", Boolean.toString(en.enabled));
            p.setProperty(k + ".x", Integer.toString(en.x));
            p.setProperty(k + ".y", Integer.toString(en.y));
        }
        p.setProperty("background", Boolean.toString(background));
        try (Writer w = Files.newBufferedWriter(FILE)) { p.store(w, "LIKE Client HUD layout"); }
        catch (IOException e) { System.err.println("[likeclient] HUD config save failed: " + e); }
    }

    public static void reset() {
        for (HudElement e : HudElement.values()) ENTRIES.put(e, new Entry(e.defaultOn, e.defaultX, e.defaultY));
        save();
    }

    private static int parse(String s, int def) {
        try { return s == null ? def : Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return def; }
    }
}
