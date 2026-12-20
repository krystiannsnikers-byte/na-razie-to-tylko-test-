package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Animated glass-style BIKI HUB. */
public final class BikiHubScreen extends Screen {
    private float intro = 0.0f;
    private static final int PANEL_W = 354;
    private static final int PANEL_H = 292;

    public BikiHubScreen() { super(Text.literal("BIKI HUB")); }

    @Override public void tick() { super.tick(); intro = Math.min(1.0f, intro + 0.075f); }

    private float ease() {
        float t = Math.max(0.0f, Math.min(1.0f, intro));
        return 1.0f - (float)Math.pow(1.0f - t, 3.0);
    }
    private int fade(int color, float factor) {
        int a = Math.max(0, Math.min(255, (int)(((color >>> 24) & 255) * factor)));
        return (a << 24) | (color & 0x00FFFFFF);
    }
    private int left() { return (width - PANEL_W) / 2; }
    private int top() { return (height - PANEL_H) / 2; }
    private int rowY(int row) { return top() + 67 + row * 25; }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float e = ease();
        int x = left(), y = top() + (int)((1.0f - e) * 22.0f);
        ctx.fill(0, 0, width, height, fade(0xB8060410, e));
        ctx.fill(x - 8, y - 8, x + PANEL_W + 8, y + PANEL_H + 8, fade(0x403B1B70, e));
        ctx.fill(x - 3, y - 3, x + PANEL_W + 3, y + PANEL_H + 3, fade(0x604B2B85, e));
        ctx.fill(x, y, x + PANEL_W, y + PANEL_H, fade(0xF20D0A18, e));
        ctx.fill(x + 1, y + 1, x + PANEL_W - 1, y + PANEL_H - 1, fade(0xE8171027, e));
        ctx.fill(x + 1, y + 1, x + PANEL_W - 1, y + 3, fade(0xFFD0A8FF, e));
        ctx.fill(x + 4, y + 4, x + PANEL_W - 4, y + 5, fade(0x5546D9E8, e));
        ctx.fill(x + 1, y + 4, x + 3, y + PANEL_H - 1, fade(0xFF7546C8, e));
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("BIKI HUB"), width / 2, y + 13, fade(0xFFF2E9FF, e));
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("TWOJE CENTRUM USTAWIEŃ"), width / 2, y + 28, fade(0xFFC6A8F5, e));
        ctx.fill(x + 18, y + 48, x + PANEL_W - 18, y + 49, fade(0x557F62A8, e));

        drawToggle(ctx, mouseX, mouseY, x, rowY(0), "HUD", BikiModClient.hudEnabled, e);
        drawToggle(ctx, mouseX, mouseY, x, rowY(1), "FPS BOOST", BikiModClient.performanceEnabled, e);
        drawToggle(ctx, mouseX, mouseY, x, rowY(2), "KEYSTROKES", BikiModClient.keystrokesEnabled, e);
        drawToggle(ctx, mouseX, mouseY, x, rowY(3), "CPS", BikiModClient.cpsEnabled, e);
        drawToggle(ctx, mouseX, mouseY, x, rowY(4), "CROSSHAIR", BikiModClient.customCrosshairEnabled, e);
        drawToggle(ctx, mouseX, mouseY, x, rowY(5), "BIKI BADGE", BikiModClient.showLogo, e);
        drawAction(ctx, mouseX, mouseY, x + 18, y + 228, PANEL_W - 36, 20, "EDYTUJ / PRZESUŃ HUD", true, e);
        drawAction(ctx, mouseX, mouseY, x + 18, y + 253, PANEL_W - 36, 20, "ZAMKNIJ", false, e);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void drawToggle(DrawContext ctx, int mx, int my, int x, int y, String label, boolean on, float e) {
        int bx = x + 18, bw = PANEL_W - 36, bh = 21;
        boolean hover = mx >= bx && mx <= bx + bw && my >= y && my <= y + bh;
        ctx.fill(bx, y, bx + bw, y + bh, fade(hover ? 0xFF3A2A50 : 0xD51B1729, e));
        ctx.fill(bx, y, bx + 2, y + bh, fade(hover ? 0xFFB88CFF : 0xFF68449A, e));
        ctx.drawTextWithShadow(textRenderer, Text.literal(label), bx + 10, y + 7, fade(0xFFEDE4FA, e));
        int sx = bx + bw - 48;
        ctx.fill(sx, y + 4, sx + 38, y + 17, fade(on ? 0xFF8050C8 : 0xFF332B40, e));
        ctx.fill(on ? sx + 25 : sx + 3, y + 6, on ? sx + 35 : sx + 13, y + 15, fade(on ? 0xFFE8D6FF : 0xFF9B8AAE, e));
        ctx.drawTextWithShadow(textRenderer, Text.literal(on ? "ON" : "OFF"), sx - 24, y + 7, fade(on ? 0xFFD8B8FF : 0xFF9E91AC, e));
    }

    private void drawAction(DrawContext ctx, int mx, int my, int x, int y, int w, int h, String label, boolean primary, float e) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int bg = primary ? (hover ? 0xFF9C68E8 : 0xFF7546B9) : (hover ? 0xFF352840 : 0xCC21182F);
        ctx.fill(x, y, x + w, y + h, fade(bg, e));
        ctx.fill(x, y, x + w, y + 1, fade(primary ? 0xFFE0C8FF : 0x667F62A8, e));
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + w / 2, y + 6, fade(0xFFFFFFFF, e));
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = left(), y = top();
        if (mx < x + 18 || mx > x + PANEL_W - 18) return super.mouseClicked(mx, my, button);
        int row = (int)((my - (y + 67)) / 25);
        if (row >= 0 && row < 6 && my >= rowY(row) && my <= rowY(row) + 21) {
            switch (row) {
                case 0 -> BikiModClient.setHudEnabled(!BikiModClient.hudEnabled);
                case 1 -> BikiModClient.setPerformanceEnabled(!BikiModClient.performanceEnabled);
                case 2 -> BikiModClient.setKeystrokesEnabled(!BikiModClient.keystrokesEnabled);
                case 3 -> BikiModClient.setCpsEnabled(!BikiModClient.cpsEnabled);
                case 4 -> BikiModClient.setCustomCrosshairEnabled(!BikiModClient.customCrosshairEnabled);
                case 5 -> BikiModClient.setShowLogo(!BikiModClient.showLogo);
            }
            return true;
        }
        if (mx >= x + 18 && mx <= x + PANEL_W - 18 && my >= y + 228 && my <= y + 248) {
            if (client != null) client.setScreen(new BikiHudEditorScreen());
            return true;
        }
        if (mx >= x + 18 && mx <= x + PANEL_W - 18 && my >= y + 253 && my <= y + 273) {
            close();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean shouldPause() { return false; }
}
