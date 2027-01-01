package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Type a song and it opens in the Spotify app's search (or in the browser). No account keys needed. */
public final class BikiSongScreen extends Screen {
    private static String last = "";
    private TextFieldWidget field;

    public BikiSongScreen() { super(Text.literal("Spotify")); }

    @Override protected void init() {
        field = new TextFieldWidget(textRenderer, width / 2 - 100, height / 2 - 10, 200, 18, Text.literal("Piosenka"));
        field.setMaxLength(80);
        field.setText(last);
        field.setPlaceholder(Text.literal("Tytuł albo wykonawca..."));
        field.setChangedListener(v -> last = v);
        addDrawableChild(field);
        setInitialFocus(field);
    }

    private void open(boolean browser) {
        String q = field.getText().trim();
        if (q.isEmpty()) return;
        String encoded = URLEncoder.encode(q, StandardCharsets.UTF_8).replace("+", "%20");
        Util.getOperatingSystem().open((browser ? "https://open.spotify.com/search/" : "spotify:search:") + encoded);
    }

    private void button(DrawContext c, int mx, int my, int x, String label) {
        Ui.round(c, x, height / 2 + 16, 98, 18, 6, Ui.inside(mx, my, x, height / 2 + 16, 98, 18) ? 0xFF37B96C : 0xFF237A47);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + 49, height / 2 + 21, 0xFFFFFFFF);
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x90000000);
        Ui.round(c, width / 2 - 114, height / 2 - 44, 228, 96, 9, 0xF21E3025);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("\u266b Znajdź piosenkę w Spotify"), width / 2, height / 2 - 32, Ui.ACCENT);
        button(c, mx, my, width / 2 - 100, "W aplikacji");
        button(c, mx, my, width / 2 + 2, "W przeglądarce");
        super.render(c, mx, my, delta);
    }

    @Override public boolean mouseClicked(double mx, double my, int b) {
        if (b == 0 && Ui.inside(mx, my, width / 2 - 100, height / 2 + 16, 98, 18)) { open(false); return true; }
        if (b == 0 && Ui.inside(mx, my, width / 2 + 2, height / 2 + 16, 98, 18)) { open(true); return true; }
        return super.mouseClicked(mx, my, b);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 257 || key == 335) { open(false); return true; }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean shouldPause() { return false; }
}
