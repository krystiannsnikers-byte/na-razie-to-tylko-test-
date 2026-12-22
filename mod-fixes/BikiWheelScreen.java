package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Round emote menu opened with V. Shows the free emote and the ones you bought. */
public final class BikiWheelScreen extends Screen {
    public BikiWheelScreen() { super(Text.literal("BIKI emotki")); }

    private List<String> ids() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, BikiCatalog.Emote> e : BikiCatalog.EMOTES.entrySet()) {
            if (e.getKey().equals("bow") || (BikiModClient.players != null && BikiModClient.players.owns(e.getKey()))) out.add(e.getKey());
        }
        return out;
    }
    private int radius() { return Math.max(70, Math.min(110, height / 3)); }
    private int hovered(double mx, double my, int count) {
        double dx = mx - width / 2.0, dy = my - height / 2.0;
        if (dx * dx + dy * dy < 24 * 24) return -1;
        double turn = (Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / count) / (Math.PI * 2);
        return (int) Math.floor((turn - Math.floor(turn)) * count);
    }
    private static void disc(DrawContext c, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            c.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, color);
        }
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        List<String> ids = ids();
        int cx = width / 2, cy = height / 2, r = radius(), sel = hovered(mx, my, ids.size());
        c.fill(0, 0, width, height, 0x66000000);
        disc(c, cx, cy, r + 34, 0xCC140E22);
        disc(c, cx, cy, 24, 0xFF2A1B42);
        for (int i = 0; i < ids.size(); i++) {
            BikiCatalog.Emote emote = BikiCatalog.EMOTES.get(ids.get(i));
            double a = Math.PI * 2 * i / ids.size() - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * r), y = cy + (int) (Math.sin(a) * r);
            disc(c, x, y, i == sel ? 29 : 25, i == sel ? emote.color() : 0xFF3A2757);
            disc(c, x, y - 4, 4, i == sel ? 0xFFFFFFFF : emote.color());
            c.drawCenteredTextWithShadow(textRenderer, Text.literal(emote.name()), x, y + 7, 0xFFFFFFFF);
        }
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("V"), cx, cy - 4, 0xFFE9D9FF);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(ids.size() > 1 ? "Kliknij emotkę" : "Kup emotki w sklepie BIKI, pojawią się tutaj"), cx, cy + r + 42, 0xFFCDB8EE);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        List<String> ids = ids();
        int sel = hovered(mx, my, ids.size());
        if (button == 0 && sel >= 0 && client != null) {
            String id = ids.get(sel);
            client.setScreen(null);
            BikiEmote.start(client, id);
        }
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_V) { close(); return true; }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean shouldPause() { return false; }
}
