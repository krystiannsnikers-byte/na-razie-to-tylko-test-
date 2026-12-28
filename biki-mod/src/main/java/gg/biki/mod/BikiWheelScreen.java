package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Round emote menu opened with V: eight places, your skin previews each emote. */
public final class BikiWheelScreen extends Screen {
    public BikiWheelScreen() { super(Text.literal("Ziple emotki")); }

    private int outer() { return Math.max(80, Math.min(120, height / 2 - 22)); }
    private int inner() { return outer() * 46 / 100; }
    private int slot(double mx, double my) { return BikiRing.slotAt(mx, my, width / 2, height / 2, inner(), outer()); }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        int cx = width / 2, cy = height / 2, out = outer(), in = inner(), hover = slot(mx, my);
        BikiRing.draw(c, cx, cy, in, out, hover);
        int core = in - 8;
        Ui.round(c, cx - core, cy - core, core * 2, core * 2, core, 0xEC181D1A);
        Ui.logo(c, cx, cy - core / 2 + 2, Math.max(8, core / 4), 1f);
        String id = hover >= 0 ? BikiModClient.config.wheel()[hover] : "";
        String label = BikiCatalog.EMOTES.containsKey(id) && BikiCatalog.owned(id) ? BikiCatalog.EMOTES.get(id).name() : hover >= 0 ? "Dodaj emotkę" : "Emotki";
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(label, core * 2 - 6)), cx, cy + 1, Ui.TEXT);
        boolean gear = Ui.inside(mx, my, cx - 9, cy + core / 2 - 5, 18, 18);
        Ui.icon(c, Ui.GEAR, cx - 4, cy + core / 2, 1, gear ? Ui.TEXT : Ui.MUTED);
    }

    private void play(int slot) {
        String id = BikiModClient.config.wheel()[slot];
        if (BikiCatalog.EMOTES.containsKey(id) && BikiCatalog.owned(id)) {
            client.setScreen(null);
            BikiEmote.start(client, id);
        } else {
            client.setScreen(new BikiEmotesScreen());
        }
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        int core = inner() - 8;
        if (Ui.inside(mx, my, width / 2 - 9, height / 2 + core / 2 - 5, 18, 18)) { client.setScreen(new BikiEmotesScreen()); return true; }
        int slot = slot(mx, my);
        if (slot >= 0) play(slot);
        return true;
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_V) { close(); return true; }
        if (key >= org.lwjgl.glfw.GLFW.GLFW_KEY_1 && key <= org.lwjgl.glfw.GLFW.GLFW_KEY_8) { play(key - org.lwjgl.glfw.GLFW.GLFW_KEY_1); return true; }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean shouldPause() { return false; }
}
