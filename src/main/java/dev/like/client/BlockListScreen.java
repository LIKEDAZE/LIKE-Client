package dev.like.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lets the player add/remove the blocks the block finder looks for. */
public class BlockListScreen extends Screen {
    private static final int PER_PAGE = 8;

    private final Screen parent;
    private TextFieldWidget input;
    private String status = "";
    private int statusColor = 0xFFAAAAAA;
    private int page = 0;

    public BlockListScreen(Screen parent) {
        super(Text.literal("LIKE Client - Block Finder"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 220;
        int x = (this.width - w) / 2;
        int y = 40;

        String keep = input == null ? "" : input.getText();
        input = new TextFieldWidget(this.textRenderer, x, y, w - 64, 20, Text.literal("Block ID"));
        input.setMaxLength(100);
        input.setText(keep);
        input.setPlaceholder(Text.literal("diamond_ore"));
        addDrawableChild(input);
        setInitialFocus(input);

        addDrawableChild(ButtonWidget.builder(Text.literal("Add"), b -> addFromInput())
                .dimensions(x + w - 60, y, 60, 20).build());

        List<String> ids = new ArrayList<>(Config.blocks);
        int pages = Math.max(1, (ids.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);

        int rowY = y + 30;
        for (int i = page * PER_PAGE; i < Math.min(ids.size(), (page + 1) * PER_PAGE); i++) {
            String id = ids.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal("§c✕"), b -> {
                Config.toggleBlock(id);
                setStatus("Removed " + id, 0xFFFF7777);
                clearAndInit();
            }).dimensions(x + w - 20, rowY, 20, 20).build());
            rowY += 22;
        }

        int navY = y + 30 + PER_PAGE * 22 + 6;
        if (pages > 1) {
            addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> { page = Math.max(0, page - 1); clearAndInit(); })
                    .dimensions(x, navY, 30, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> { page = Math.min(pages - 1, page + 1); clearAndInit(); })
                    .dimensions(x + w - 30, navY, 30, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(x + 40, navY, w - 80, 20).build());
    }

    private void addFromInput() {
        String raw = input.getText().trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (raw.isEmpty()) return;
        if (!raw.contains(":")) raw = "minecraft:" + raw;

        if (!OreScanner.isValidBlockId(raw)) {
            setStatus("Unknown block: " + raw, 0xFFFF5555);
            return;
        }
        if (Config.blocks.contains(raw)) {
            setStatus(raw + " is already in the list", 0xFFFFFF55);
            return;
        }
        Config.toggleBlock(raw);
        input.setText("");
        setStatus("Added " + raw, 0xFF55FF55);
        clearAndInit();
    }

    private void setStatus(String s, int color) {
        status = s;
        statusColor = color;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int w = 220;
        int x = (this.width - w) / 2;
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 14, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(status), this.width / 2, 28, statusColor);

        List<String> ids = new ArrayList<>(Config.blocks);
        if (ids.isEmpty()) {
            ctx.drawTextWithShadow(this.textRenderer, "No blocks yet. Type an ID or look at a block and press N.", x, 76, 0xFFAAAAAA);
        }
        int rowY = 70;
        for (int i = page * PER_PAGE; i < Math.min(ids.size(), (page + 1) * PER_PAGE); i++) {
            String id = ids.get(i);
            boolean valid = OreScanner.isValidBlockId(id);
            ctx.drawTextWithShadow(this.textRenderer, id + (valid ? "" : "  (unknown)"), x + 2, rowY + 6,
                    valid ? 0xFFFFFFFF : 0xFFFF5555);
            rowY += 22;
        }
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
