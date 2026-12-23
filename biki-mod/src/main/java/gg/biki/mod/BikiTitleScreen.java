package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import java.util.ArrayList;
import java.util.List;

/** BIKI main menu in place of the vanilla one. */
public final class BikiTitleScreen extends Screen {
    private record Button(String label, String[] icon, int x, int y, int w, int h, boolean primary, Runnable run) {}
    private final List<Button> buttons = new ArrayList<>();
    private int cx, top;
    private final long opened = System.currentTimeMillis();

    public BikiTitleScreen() { super(Text.literal("BIKI")); }

    public static void openShop() {
        String base = BikiModClient.config != null && BikiModClient.config.connected() ? BikiModClient.config.apiUrl.replaceAll("/$", "") : null;
        if (base != null) Util.getOperatingSystem().open(base + "/#sklep");
    }

    @Override protected void init() {
        buttons.clear();
        cx = width / 2;
        top = Math.max(8, height / 2 - 112);
        int y = top + 92;
        buttons.add(new Button("TRYB JEDNOOSOBOWY", null, cx - 80, y, 160, 20, false, () -> client.setScreen(new SelectWorldScreen(this))));
        buttons.add(new Button("TRYB WIELOOSOBOWY", null, cx - 80, y + 24, 160, 20, false, () -> client.setScreen(new MultiplayerScreen(this))));
        buttons.add(new Button("SKLEP", null, cx - 80, y + 48, 160, 20, true, BikiTitleScreen::openShop));
        String[][] icons = {Ui.SLIDERS, Ui.EMOTE, Ui.GEAR, Ui.GLOBE, Ui.EXIT};
        String[] names = {"Ustawienia BIKI", "Emotki (w grze)", "Opcje Minecraft", "Język", "Wyjdź z gry"};
        Runnable[] runs = {
                () -> client.setScreen(new BikiHubScreen()),
                () -> {},
                () -> client.setScreen(new OptionsScreen(this, client.options)),
                () -> client.setScreen(new LanguageOptionsScreen(this, client.options, client.getLanguageManager())),
                () -> client.scheduleStop()
        };
        int x = cx - (icons.length * 26 - 4) / 2;
        for (int i = 0; i < icons.length; i++) buttons.add(new Button(names[i], icons[i], x + i * 26, y + 82, 22, 22, false, runs[i]));
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        float in = Math.min(1f, (System.currentTimeMillis() - opened) / 450f);
        BikiBackdrop.draw(c, width, height, 1f);
        int lift = (int) ((1f - in) * (1f - in) * 18);
        Ui.logo(c, cx, top + 30 + lift, 28, in);
        int scale = 2;
        Ui.word(c, "BIKI CLIENT", cx - Ui.wordWidth("BIKI CLIENT", scale) / 2, top + 66 + lift, scale, Ui.alpha(Ui.TEXT, Math.max(0.1f, in)));
        for (Button b : buttons) {
            boolean hover = Ui.inside(mx, my, b.x(), b.y(), b.w(), b.h());
            int fill = b.primary() ? (hover ? 0xFFFFFFFF : 0xFFEDE7F9) : (hover ? 0xF5373145 : 0xD81A1822);
            Ui.round(c, b.x(), b.y() - (hover ? 1 : 0), b.w(), b.h(), 5, fill);
            if (b.icon() == null) {
                int tx = b.x() + (b.w() - textRenderer.getWidth(b.label())) / 2;
                c.drawText(textRenderer, Text.literal(b.label()), tx, b.y() + 6 - (hover ? 1 : 0), b.primary() ? 0xFF17131F : Ui.TEXT, false);
            } else {
                Ui.icon(c, b.icon(), b.x() + 7, b.y() + 7 - (hover ? 1 : 0), 1, Ui.TEXT);
                if (hover) c.drawCenteredTextWithShadow(textRenderer, Text.literal(b.label()), cx, b.y() + 28, Ui.TEXT);
            }
        }
        String name = client.getSession().getUsername();
        int chip = textRenderer.getWidth(name) + 34;
        Ui.round(c, 6, 6, chip, 22, 6, 0xD81A1822);
        Ui.logo(c, 17, 17, 7, 1f);
        c.drawText(textRenderer, Text.literal(name), 28, 13, Ui.TEXT, false);
        c.drawText(textRenderer, Text.literal("BIKI MOD " + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("biki_mod").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("")), 6, height - 12, Ui.MUTED, false);
        super.render(c, mx, my, delta);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Button b : buttons) {
                if (Ui.inside(mx, my, b.x(), b.y(), b.w(), b.h())) {
                    client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1f));
                    b.run().run();
                    return true;
                }
            }
        }
        return false;
    }
    @Override public boolean shouldCloseOnEsc() { return false; }
}
