package dev.like.client.hud;

/**
 * Every movable HUD piece. Default positions are in scaled GUI pixels from the top-left;
 * negative X means "distance from the right edge, minus one" so the defaults look right at any window size.
 */
public enum HudElement {
    FPS("FPS", true, 4, 60),
    CPS("CPS", true, 4, 76),
    PING("Ping", true, 4, 92),
    COORDS("Coordinates", true, 4, 108),
    DIRECTION("Direction", true, 4, 124),
    KEYSTROKES("Keystrokes", true, 4, 150),
    ARMOR("Armor", true, -5, 60),
    POTIONS("Potion effects", true, -5, 160);

    public final String label;
    public final boolean defaultOn;
    public final int defaultX, defaultY;

    HudElement(String label, boolean defaultOn, int defaultX, int defaultY) {
        this.label = label;
        this.defaultOn = defaultOn;
        this.defaultX = defaultX;
        this.defaultY = defaultY;
    }
}
