package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;

/** The eight-slot emote ring shared by the V wheel and the emote window. */
final class BikiRing {
    private BikiRing() {}

    static int slotAt(double mx, double my, int cx, int cy, int inner, int outer) {
        double dx = mx - cx, dy = my - cy, d = Math.sqrt(dx * dx + dy * dy);
        if (d < inner || d > outer) return -1;
        double turn = (Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / 8) / (Math.PI * 2);
        return (int) ((turn - Math.floor(turn)) * 8) % 8;
    }

    /** Draws your own skin doing the emote inside the given box. */
    static void figure(DrawContext c, String emote, int x, int y, int w, int h) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        BikiEmote.preview(mc.player.getUuid(), emote);
        try {
            InventoryScreen.drawEntity(c, x, y, x + w, y + h, (int) (h / 2.45f), 0.0625f, x + w / 2f + 24, y + h / 2f - 8, mc.player);
        } finally {
            BikiEmote.preview(mc.player.getUuid(), null);
        }
    }

    static void draw(DrawContext c, int cx, int cy, int inner, int outer, int hover) {
        for (int y = -outer; y <= outer; y++) {
            int runStart = 0, runColor = 0;
            for (int x = -outer; x <= outer + 1; x++) {
                int color = 0;
                double d = Math.sqrt(x * x + y * y);
                if (d >= inner && d <= outer) {
                    double turn = (Math.atan2(y, x) + Math.PI / 2 + Math.PI / 8) / (Math.PI * 2);
                    turn = (turn - Math.floor(turn)) * 8;
                    int slot = (int) turn % 8;
                    double edge = Math.min(turn - Math.floor(turn), Math.ceil(turn) - turn) * d * Math.PI / 4;
                    boolean on = slot == hover;
                    color = on && (edge < 1.3 || d > outer - 1.5 || d < inner + 1.5) ? 0xFFE8E6EE : on ? 0xF0393C44 : 0xEC18191D;
                }
                if (color != runColor) {
                    if (runColor != 0) c.fill(cx + runStart, cy + y, cx + x, cy + y + 1, runColor);
                    runStart = x;
                    runColor = color;
                }
            }
        }
        String[] slots = BikiModClient.config.wheel();
        int mid = (inner + outer) / 2, size = (outer - inner);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8 - Math.PI / 2;
            int x = cx + (int) Math.round(Math.cos(a) * mid), y = cy + (int) Math.round(Math.sin(a) * mid);
            String id = slots[i];
            if (BikiCatalog.EMOTES.containsKey(id) && BikiCatalog.owned(id)) {
                figure(c, id, x - size / 2, y - size / 2 - 3, size, size);
            } else {
                c.fill(x - 6, y - 1, x + 7, y + 1, 0xFF6B6E78);
                c.fill(x - 1, y - 6, x + 1, y + 7, 0xFF6B6E78);
            }
            MinecraftClient mc = MinecraftClient.getInstance();
            int nx = cx + (int) Math.round(Math.cos(a) * (inner + 7)), ny = cy + (int) Math.round(Math.sin(a) * (inner + 7));
            c.drawText(mc.textRenderer, Text.literal(String.valueOf(i + 1)), nx - 2, ny - 4, Ui.MUTED, false);
        }
    }
}
