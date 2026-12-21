package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Animated glass-style HUD editor with draggable, persistent previews. */
public final class BikiHudEditorScreen extends Screen {
    private String dragging = null;
    private int ox, oy;
    private float intro = 0.0f;

    public BikiHudEditorScreen() { super(Text.literal("BIKI HUD EDITOR")); }
    @Override public void tick() { super.tick(); intro = Math.min(1.0f, intro + 0.08f); }
    private float ease() { float t = Math.max(0, Math.min(1, intro)); return 1.0f - (float)Math.pow(1.0f - t, 3.0); }
    private int fade(int color, float factor) { int a = Math.max(0, Math.min(255, (int)(((color >>> 24) & 255) * factor))); return (a << 24) | (color & 0x00FFFFFF); }
    private boolean hit(double x, double y, int px, int py, int w, int h) { return x >= px && x <= px + w && y >= py && y <= py + h; }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        float e = ease();
        BikiHud.ensurePositions(width, height);
        c.fill(0, 0, width, height, fade(0xC8060410, e));
        int panelW = Math.min(620, width - 32), panelH = 112;
        int px = (width - panelW) / 2, py = 58 + (int)((1.0f - e) * 18);
        c.fill(px - 4, py - 4, px + panelW + 4, py + panelH + 4, fade(0x402A1450, e));
        c.fill(px, py, px + panelW, py + panelH, fade(0xE8171027, e));
        c.fill(px, py, px + panelW, py + 2, fade(0xFFAA7AFF, e));
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("BIKI HUD EDITOR"), width / 2, 20, fade(0xFFF2E9FF, e));
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("PRZECIĄGAJ WIDGETY • ZMIANY ZAPISUJĄ SIĘ AUTOMATYCZNIE"), width / 2, 36, fade(0xFFC6A8F5, e));
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("FPS / PING / XYZ"), px + panelW / 2, py + 10, fade(0xFFE9D9FF, e));
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("KEYSTROKES  •  WASD / LMB / RMB"), px + panelW / 2, py + 25, fade(0xFFB999FF, e));

        int x = BikiHud.infoX(), y = BikiHud.infoY();
        drawWidget(c, mx, my, x, y, 192, 58, "BIKI / PERFORMANCE", e);
        c.drawTextWithShadow(textRenderer, Text.literal("FPS 120   PING 35 ms"), x + 8, y + 24, fade(0xFFFFFFFF, e));
        c.drawTextWithShadow(textRenderer, Text.literal("XYZ 120 / 64 / -30"), x + 8, y + 40, fade(0xFFD8C9F0, e));
        x = BikiHud.keysX(); y = BikiHud.keysY();
        boolean keyHover = hit(mx, my, x, y, 104, 72);
        c.fill(x - 3, y - 3, x + 107, y + 75, fade(keyHover ? 0xFF8052B5 : 0x603E2B59, e));
        c.fill(x,y,x+104,y+72,fade(0xE8171027,e));
        key(c, "W", x + 42, y + 4); key(c, "A", x + 20, y + 26); key(c, "S", x + 42, y + 26); key(c, "D", x + 64, y + 26);
        key(c, "LMB", x + 7, y + 49); key(c, "RMB", x + 57, y + 49);
        x = BikiHud.crossX(); y = BikiHud.crossY();
        boolean crossHover = hit(mx, my, x - 5, y - 5, 23, 23);
        c.fill(x - 5, y - 5, x + 18, y + 18, fade(crossHover ? 0x557F52B5 : 0x333E2B59, e));
        c.fill(x, y + 5, x + 13, y + 8, fade(0xFFB999FF, e));
        c.fill(x + 5, y, x + 8, y + 13, fade(0xFFB999FF, e));

        drawAction(c, mx, my, width / 2 - 112, height - 48, 105, "PRZYWRÓĆ UKŁAD", false, e);
        drawAction(c, mx, my, width / 2 + 7, height - 48, 105, "ZAPISZ I WRÓĆ", true, e);
        super.render(c, mx, my, delta);
    }

    private void drawWidget(DrawContext c, int mx, int my, int x, int y, int w, int h, String title, float e) {
        boolean hover = hit(mx, my, x, y, w, h);
        c.fill(x - 2, y - 2, x + w + 2, y + h + 2, fade(hover ? 0xFFB58AFF : 0x775E3A87, e));
        c.fill(x, y, x + w, y + h, fade(0xE8171027, e));
        c.fill(x, y, x + w, y + 2, fade(0xFF9B6BE0, e));
        c.drawTextWithShadow(textRenderer, Text.literal(title), x + 8, y + 8, fade(0xFFE9D9FF, e));
    }
    private void key(DrawContext c, String label, int x, int y) {
        c.fill(x - 1, y - 1, x + 19, y + 19, 0x995B3B7A);
        c.fill(x, y, x + 18, y + 18, 0xFF8757D8);
        c.fill(x + 1, y + 1, x + 17, y + 3, 0xFFFFD6FF);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + 9, y + 5, 0xFFFFFFFF);
    }
    private void drawAction(DrawContext c, int mx, int my, int x, int y, int w, String label, boolean primary, float e) {
        boolean hover = hit(mx, my, x, y, w, 20);
        c.fill(x, y, x + w, y + 20, fade(primary ? (hover ? 0xFF925CE0 : 0xFF6337A5) : (hover ? 0xFF352840 : 0xCC21182F), e));
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + w / 2, y + 6, fade(0xFFFFFFFF, e));
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            if (hit(x, y, width / 2 - 112, height - 48, 105, 20)) { BikiHud.reset(width, height); return true; }
            if (hit(x, y, width / 2 + 7, height - 48, 105, 20)) { BikiHud.save(); close(); return true; }
            int px = BikiHud.infoX(), py = BikiHud.infoY();
            if (hit(x, y, px, py, 192, 58)) { dragging = "info"; ox = (int)x - px; oy = (int)y - py; return true; }
            px = BikiHud.keysX(); py = BikiHud.keysY();
            if (hit(x, y, px - 3, py - 3, 110, 78)) { dragging = "keys"; ox = (int)x - px; oy = (int)y - py; return true; }
            px = BikiHud.crossX(); py = BikiHud.crossY();
            if (hit(x, y, px - 5, py - 5, 23, 23)) { dragging = "cross"; ox = (int)x - px; oy = (int)y - py; return true; }
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging != null && button == 0) { BikiHud.move(dragging, (int)x - ox, (int)y - oy, width, height); return true; }
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && dragging != null) { dragging = null; BikiHud.save(); return true; }
        return super.mouseReleased(x, y, button);
    }
    @Override public void close() { BikiHud.save(); if (client != null) client.setScreen(new BikiHubScreen()); }
    @Override public boolean shouldPause() { return false; }
}
