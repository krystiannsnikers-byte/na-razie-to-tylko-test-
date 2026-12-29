package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** HUD editor: the real HUD stays on screen, every element gets a frame and can be dragged. */
public final class BikiHudEditorScreen extends Screen {
    private String dragging;
    private BikiHuds.Chip chip;
    private int ox, oy;

    public BikiHudEditorScreen() { super(Text.literal("ZIPLE HUD EDITOR")); }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    private void frame(DrawContext c, int mx, int my, int x, int y, int w, int h) {
        int color = Ui.inside(mx, my, x, y, w, h) ? BikiTheme.light() : BikiTheme.accent(150);
        c.fill(x - 2, y - 2, x + w + 2, y - 1, color);
        c.fill(x - 2, y + h + 1, x + w + 2, y + h + 2, color);
        c.fill(x - 2, y - 1, x - 1, y + h + 1, color);
        c.fill(x + w + 1, y - 1, x + w + 2, y + h + 1, color);
    }
    private int buttonsX() { return width / 2 - 108; }
    private void buttonAt(DrawContext c, int mx, int my, int x, String label) {
        int y = height / 2 + 24;
        Ui.round(c, x, y, 105, 18, 5, Ui.inside(mx, my, x, y, 105, 18) ? Ui.ACCENT : 0xE0121A15);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + 52, y + 5, 0xFFFFFFFF);
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        BikiHud.ensurePositions(width, height);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Przeciągaj ramki. Zapisuje się samo."), width / 2, height / 2 - 24, 0xFFFFFFFF);
        if (!BikiModClient.hudEnabled) c.drawCenteredTextWithShadow(textRenderer, Text.literal("Włącz najpierw „Cały HUD”"), width / 2, height / 2 - 12, 0xFFFFD877);
        float s = BikiTheme.scale();
        frame(c, mx, my, BikiHud.infoX(), BikiHud.infoY(), Math.round(BikiWidgets.cardW * s), Math.round(BikiWidgets.cardH * s));
        if (BikiModClient.keystrokesEnabled) frame(c, mx, my, BikiHud.keysX(), BikiHud.keysY() + 80 - Math.round(80 * s), Math.round(104 * s), Math.round(80 * s));
        int[] e = BikiPanels.effects, q = BikiPanels.eq;
        if (e[2] > 0) frame(c, mx, my, e[0], e[1], e[2], e[3]);
        if (q[2] > 0) frame(c, mx, my, q[0], q[1], q[2], q[3]);
        for (BikiHuds.Chip h : BikiHuds.all()) if (h.on() && h.bw > 0) frame(c, mx, my, h.bx, h.by, h.bw, h.bh);
        if (BikiModClient.customCrosshairEnabled) frame(c, mx, my, BikiHud.crossX(), BikiHud.crossY(), 13, 13);
        buttonAt(c, mx, my, buttonsX(), "Ułóż od nowa");
        buttonAt(c, mx, my, buttonsX() + 111, "Gotowe");
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return super.mouseClicked(x, y, button);
        int by = height / 2 + 24;
        if (Ui.inside(x, y, buttonsX(), by, 105, 18)) { BikiHud.reset(width, height); BikiHuds.resetPositions(); return true; }
        if (Ui.inside(x, y, buttonsX() + 111, by, 105, 18)) { close(); return true; }
        float s = BikiTheme.scale();
        for (BikiHuds.Chip h : BikiHuds.all()) {
            if (h.on() && h.bw > 0 && Ui.inside(x, y, h.bx, h.by, h.bw, h.bh)) { chip = h; ox = (int) x - h.bx; oy = (int) y - h.by; return true; }
        }
        int[] e = BikiPanels.effects, q = BikiPanels.eq;
        if (e[2] > 0 && Ui.inside(x, y, e[0], e[1], e[2], e[3])) return grab("effects", x, y, e[0], e[1]);
        if (q[2] > 0 && Ui.inside(x, y, q[0], q[1], q[2], q[3])) return grab("eq", x, y, q[0], q[1]);
        if (BikiModClient.customCrosshairEnabled && Ui.inside(x, y, BikiHud.crossX(), BikiHud.crossY(), 13, 13)) return grab("cross", x, y, BikiHud.crossX(), BikiHud.crossY());
        if (Ui.inside(x, y, BikiHud.infoX(), BikiHud.infoY(), Math.round(BikiWidgets.cardW * s), Math.round(BikiWidgets.cardH * s))) return grab("info", x, y, BikiHud.infoX(), BikiHud.infoY());
        if (Ui.inside(x, y, BikiHud.keysX(), BikiHud.keysY() + 80 - Math.round(80 * s), Math.round(104 * s), Math.round(80 * s))) return grab("keys", x, y, BikiHud.keysX(), BikiHud.keysY());
        return super.mouseClicked(x, y, button);
    }
    private boolean grab(String id, double x, double y, int ex, int ey) { dragging = id; ox = (int) x - ex; oy = (int) y - ey; return true; }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (chip != null) { BikiHuds.move(chip, (int) x - ox, (int) y - oy); return true; }
        if (dragging != null) { BikiHud.move(dragging, (int) x - ox, (int) y - oy, width, height); return true; }
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if (chip != null || dragging != null) { chip = null; dragging = null; BikiHud.save(); BikiHuds.save(); return true; }
        return super.mouseReleased(x, y, button);
    }
    @Override public void close() { BikiHud.save(); BikiHuds.save(); if (client != null) client.setScreen(new BikiHubScreen()); }
    @Override public boolean shouldPause() { return false; }
}
