package dev.like.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Simple menu (Right Shift) with an on/off button per module. */
public class ToggleScreen extends Screen {
    private final Screen parent;

    public ToggleScreen(Screen parent) {
        super(Text.literal("LIKE Client"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 180, h = 20, gap = 24;
        int x = (this.width - w) / 2;
        int y = this.height / 2 - 80;

        addToggle(x, y, w, h, "Fly", () -> Modules.fly,
                () -> Modules.setFly(this.client, !Modules.fly));
        addToggle(x, y + gap, w, h, "Fullbright", () -> Modules.fullbright,
                () -> Modules.setFullbright(this.client, !Modules.fullbright));
        addToggle(x, y + gap * 2, w, h, "Block Finder", () -> Modules.oreScanner,
                () -> Modules.oreScanner = !Modules.oreScanner);
        addToggle(x, y + gap * 3, w, h, "Auto Tool", () -> Modules.autoTool,
                () -> Modules.autoTool = !Modules.autoTool);

        addDrawableChild(ButtonWidget.builder(Text.literal("Choose blocks..."), b -> this.client.setScreen(new BlockListScreen(this)))
                .dimensions(x, y + gap * 4 + 8, w, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reload config"), b -> Config.load())
                .dimensions(x, y + gap * 5 + 8, w, h).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(x, y + gap * 6 + 8, w, h).build());
    }

    private void addToggle(int x, int y, int w, int h, String name,
                           java.util.function.BooleanSupplier state, Runnable toggle) {
        addDrawableChild(ButtonWidget.builder(label(name, state.getAsBoolean()), b -> {
            toggle.run();
            b.setMessage(label(name, state.getAsBoolean()));
        }).dimensions(x, y, w, h).build());
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "§aON" : "§cOFF"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 100, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
