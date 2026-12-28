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
    private int top;
    private final long opened = System.currentTimeMillis();

    public BikiTitleScreen() { super(Text.literal("Ziple Client")); }

    public static void openShop() {
        String base = BikiModClient.config != null && BikiModClient.config.connected() ? BikiModClient.config.apiUrl.replaceAll("/$", "") : null;
        if (base != null) Util.getOperatingSystem().open(base + "/#sklep");
    }

    private int side;

    @Override protected void init() {
        buttons.clear();
        side = Math.max(150, Math.min(190, width / 3));
        top = Math.max(6, height / 2 - 118);
        String[] labels = {"Graj sam", "Multiplayer", "Sklep Ziple", "Ustawienia Ziple", "Opcje", "Język", "Wyjdź"};
        String[][] icons = {Ui.SWORD, Ui.GLOBE, Ui.SHOP, Ui.SLIDERS, Ui.GEAR, Ui.TAG, Ui.EXIT};
        Runnable[] runs = {
                () -> client.setScreen(new SelectWorldScreen(this)),
                () -> client.setScreen(new MultiplayerScreen(this)),
                BikiTitleScreen::openShop,
                () -> client.setScreen(new BikiHubScreen()),
                () -> client.setScreen(new OptionsScreen(this, client.options)),
                () -> client.setScreen(new LanguageOptionsScreen(this, client.options, client.getLanguageManager())),
                () -> client.scheduleStop()
        };
        int y = top + 58;
        for (int i = 0; i < labels.length; i++) {
            int h = i < 2 ? 24 : 19;
            buttons.add(new Button(labels[i], icons[i], 12, y, side - 24, h, i == 2, runs[i]));
            y += h + 4;
        }
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        float in = Math.min(1f, (System.currentTimeMillis() - opened) / 450f);
        BikiBackdrop.draw(c, width, height, 1f);
        int slide = (int) ((1f - in) * (1f - in) * side);
        c.fill(-slide, 0, side - slide, height, 0xD00D1B12);
        c.fill(side - slide, 0, side - slide + 1, height, 0xFF36804F);
        Ui.logo(c, 30 - slide, top + 28, 17, 1f);
        Ui.word(c, "ZIPLE", 54 - slide, top + 19, 2, Ui.TEXT);
        c.drawText(textRenderer, Text.literal("CLIENT"), 54 - slide, top + 40, 0xFF7DF4A5, false);
        for (Button b : buttons) {
            boolean hover = Ui.inside(mx, my, b.x(), b.y(), b.w(), b.h());
            int x = b.x() - slide + (hover ? 3 : 0);
            int fill = b.primary() ? (hover ? 0xFF70F39C : Ui.ACCENT) : (hover ? 0xF5334438 : 0xD81C2B21);
            Ui.round(c, x, b.y(), b.w(), b.h(), 6, fill);
            if (hover) c.fill(x, b.y() + 4, x + 2, b.y() + b.h() - 4, 0xFFFFFFFF);
            Ui.icon(c, b.icon(), x + 9, b.y() + (b.h() - 9) / 2, 1, Ui.TEXT);
            c.drawText(textRenderer, Text.literal(b.label()), x + 26, b.y() + (b.h() - 7) / 2, Ui.TEXT, false);
        }
        int center = side + (width - side) / 2;
        String time = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        c.getMatrices().push();
        c.getMatrices().translate(center, height * 0.22f, 0f);
        c.getMatrices().scale(4f, 4f, 1f);
        c.drawText(textRenderer, Text.literal(time), -textRenderer.getWidth(time) / 2, 0, Ui.TEXT, false);
        c.getMatrices().pop();
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("Cześć, " + client.getSession().getUsername() + "!"), center, (int) (height * 0.22f) + 38, 0xFFA1F7BE);
        String version = "Ziple Client · mod " + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("biki_mod").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        c.drawText(textRenderer, Text.literal(version), width - textRenderer.getWidth(version) - 6, height - 12, Ui.MUTED, false);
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
