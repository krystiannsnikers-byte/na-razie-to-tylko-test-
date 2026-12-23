package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Mod menu: one rounded window with every category visible at once and a search box. */
public final class BikiHubScreen extends Screen {
    private record Row(Supplier<String> label, BooleanSupplier on, Runnable click) {}
    private record Category(String name, int color, List<Row> rows) {}
    private record Box(Row row, int x, int y, int w) {}
    private static final int ROW = 16, HEAD = 20, GAP = 6;
    private final List<Category> categories = new ArrayList<>();
    private final List<Box> boxes = new ArrayList<>();
    private TextFieldWidget search;
    private int scroll, maxScroll, px, py, pw, ph;
    private float intro;

    public BikiHubScreen() { super(Text.literal("BIKI")); }

    private static Row toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        return new Row(() -> name, get, () -> { set.accept(!get.getAsBoolean()); BikiClientFeatures.save(); });
    }
    private static Row action(Supplier<String> name, Runnable run) { return new Row(name, null, run); }
    private static void sounds(List<Row> rows, String name, int kind, BooleanSupplier get, Consumer<Boolean> set) {
        rows.add(toggle(name, get, set));
        rows.add(action(() -> "Styl: " + BikiClientFeatures.styleName(kind).toLowerCase(Locale.ROOT), () -> BikiClientFeatures.nextStyle(kind)));
        rows.add(action(() -> "Głośność: " + BikiClientFeatures.volumePercent(kind) + "%", () -> BikiClientFeatures.nextVolume(kind)));
    }

    @Override protected void init() {
        pw = Math.min(width - 20, 460);
        ph = Math.min(height - 20, 290);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        String old = search == null ? "" : search.getText();
        search = new TextFieldWidget(textRenderer, px + pw / 2 - 66, py + 13, 140, 12, Text.literal("Szukaj"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Szukaj funkcji"));
        search.setText(old);
        search.setChangedListener(v -> scroll = 0);
        addDrawableChild(search);

        categories.clear();
        List<Row> hud = List.of(
                toggle("HUD", () -> BikiModClient.hudEnabled, BikiModClient::setHudEnabled),
                toggle("Licznik CPS", () -> BikiModClient.cpsEnabled, BikiModClient::setCpsEnabled),
                toggle("Keystrokes", () -> BikiModClient.keystrokesEnabled, BikiModClient::setKeystrokesEnabled),
                toggle("Własny celownik", () -> BikiModClient.customCrosshairEnabled, BikiModClient::setCustomCrosshairEnabled),
                action(() -> "Przesuń HUD", () -> client.setScreen(new BikiHudEditorScreen())));
        List<Row> visual = List.of(
                toggle("Logo przy nicku", () -> BikiModClient.showLogo, BikiModClient::setShowLogo),
                toggle("Hitboxy", () -> BikiClientFeatures.hitboxes, v -> BikiClientFeatures.hitboxes = v),
                action(() -> "Emotki", () -> client.setScreen(new BikiEmotesScreen())),
                action(() -> "Koło emotek (V)", () -> client.setScreen(new BikiWheelScreen())));
        List<Row> fps = List.of(
                toggle("FPS Boost", () -> BikiModClient.performanceEnabled, BikiModClient::setPerformanceEnabled),
                action(() -> "Profil: max FPS", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.LOW)),
                action(() -> "Profil: ładnie", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.QUALITY)));
        List<Row> sound = new ArrayList<>();
        sounds(sound, "Bicie", BikiClientFeatures.HIT, () -> BikiClientFeatures.hitSounds, v -> BikiClientFeatures.hitSounds = v);
        sounds(sound, "Stawianie", BikiClientFeatures.PLACE, () -> BikiClientFeatures.placeSounds, v -> BikiClientFeatures.placeSounds = v);
        sounds(sound, "Klawiatura", BikiClientFeatures.KEY, () -> BikiClientFeatures.keyboardSounds, v -> BikiClientFeatures.keyboardSounds = v);
        sound.add(toggle("Dźwięki myszy", () -> BikiClientFeatures.mouseSounds, v -> BikiClientFeatures.mouseSounds = v));
        List<Row> music = List.of(
                action(() -> "Play / pauza", BikiClientFeatures::spotifyPlayPause),
                action(() -> "Następny utwór", BikiClientFeatures::spotifyNext),
                action(() -> "Poprzedni utwór", BikiClientFeatures::spotifyPrevious));
        categories.add(new Category("HUD", 0xFFB88AFF, hud));
        categories.add(new Category("WIZUALNE", 0xFFFF6FAE, visual));
        categories.add(new Category("DŹWIĘKI", 0xFFFFB45E, sound));
        categories.add(new Category("FPS", 0xFF5BE0C0, fps));
        categories.add(new Category("SPOTIFY", 0xFF62D66A, music));
    }

    @Override public void tick() { intro = Math.min(1f, intro + 0.25f); }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        BikiClientFeatures.volumePercent(BikiClientFeatures.HIT); // makes sure saved settings are loaded
        c.fill(0, 0, width, height, 0x66000000);
        Ui.round(c, px, py, pw, ph, 8, Ui.BG);
        Ui.logo(c, px + 18, py + 18, 9, 1f);
        c.drawText(textRenderer, Text.literal("BIKI CLIENT"), px + 32, py + 10, Ui.TEXT, false);
        c.drawText(textRenderer, Text.literal(client.getCurrentFps() + " FPS"), px + 32, py + 20, Ui.MUTED, false);
        Ui.round(c, px + pw / 2 - 84, py + 8, 168, 20, 6, Ui.CARD);
        Ui.icon(c, Ui.SEARCH, px + pw / 2 - 77, py + 15, 1, Ui.MUTED);
        Ui.round(c, px + pw - 28, py + 8, 20, 20, 5, Ui.inside(mx, my, px + pw - 28, py + 8, 20, 20) ? 0xFF8A2E4A : Ui.CARD);
        Ui.icon(c, Ui.CLOSE, px + pw - 21, py + 15, 1, Ui.TEXT);

        int top = py + 36, bottom = py + ph - 8;
        int count = Math.max(2, Math.min(4, (pw - GAP) / 108));
        int w = (pw - 16 - GAP * (count - 1)) / count;
        int[] heights = new int[count];
        int slide = (int) ((1f - intro) * 10);
        String query = search.getText().toLowerCase(Locale.ROOT).trim();
        boxes.clear();
        c.enableScissor(px + 4, top, px + pw - 4, bottom);
        for (Category category : categories) {
            boolean whole = query.isEmpty() || category.name().toLowerCase(Locale.ROOT).contains(query);
            List<Row> rows = category.rows().stream().filter(r -> whole || r.label().get().toLowerCase(Locale.ROOT).contains(query)).toList();
            if (rows.isEmpty()) continue;
            int column = 0;
            for (int i = 1; i < count; i++) if (heights[i] < heights[column]) column = i;
            int x = px + 8 + column * (w + GAP), y = top + heights[column] - scroll + slide;
            int h = HEAD + rows.size() * ROW + 4;
            Ui.round(c, x, y, w, h, 6, Ui.CARD);
            Ui.round(c, x + 7, y + 7, 4, 8, 2, category.color());
            c.drawText(textRenderer, Text.literal(category.name()), x + 15, y + 7, Ui.TEXT, false);
            int ry = y + HEAD;
            for (Row row : rows) {
                boolean on = row.on() != null && row.on().getAsBoolean();
                if (Ui.inside(mx, my, x + 3, ry, w - 6, ROW) && my >= top && my < bottom) Ui.round(c, x + 3, ry, w - 6, ROW - 1, 4, Ui.CARD_HOVER);
                int room = w - (row.on() == null ? 14 : 36);
                c.drawText(textRenderer, Text.literal(textRenderer.trimToWidth(row.label().get(), room)), x + 8, ry + 4,
                        row.on() == null || on ? Ui.TEXT : Ui.MUTED, false);
                if (row.on() != null) Ui.toggle(c, x + w - 25, ry + 2, on);
                boxes.add(new Box(row, x, ry, w));
                ry += ROW;
            }
            heights[column] += h + GAP;
        }
        c.disableScissor();
        int tallest = 0;
        for (int h : heights) tallest = Math.max(tallest, h);
        maxScroll = Math.max(0, tallest - (bottom - top));
        scroll = Math.min(scroll, maxScroll);
        if (maxScroll > 0) {
            int bar = Math.max(20, (bottom - top) * (bottom - top) / (tallest));
            Ui.round(c, px + pw - 5, top + (bottom - top - bar) * scroll / maxScroll, 3, bar, 1, Ui.LINE);
        }
        super.render(c, mx, my, delta);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && Ui.inside(mx, my, px + pw - 28, py + 8, 20, 20)) { close(); return true; }
        if (button == 0 && my >= py + 36 && my < py + ph - 8) {
            for (Box box : boxes) {
                if (Ui.inside(mx, my, box.x() + 3, box.y(), box.w() - 6, ROW)) {
                    BikiClientFeatures.click(client);
                    box.row().click().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (vertical * 24)));
        return true;
    }
    @Override public boolean shouldPause() { return false; }
}
