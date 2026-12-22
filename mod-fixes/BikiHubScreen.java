package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Click GUI: every category visible at once, one click per setting. */
public final class BikiHubScreen extends Screen {
    private record Row(Supplier<String> label, BooleanSupplier on, Runnable click) {}
    private record Category(String name, int color, List<Row> rows) {}
    private record Box(Row row, int x, int y, int w) {}
    private static final int ROW = 16, HEAD = 20, GAP = 6, TOP = 34;
    private final List<Category> categories = new ArrayList<>();
    private final List<Box> boxes = new ArrayList<>();
    private int scroll, maxScroll;
    private float intro;

    public BikiHubScreen() { super(Text.literal("BIKI")); }

    private static Row toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        return new Row(() -> name, get, () -> { set.accept(!get.getAsBoolean()); BikiClientFeatures.save(); });
    }
    private static Row action(Supplier<String> name, Runnable run) { return new Row(name, null, run); }
    private void sounds(List<Row> rows, String name, int kind, BooleanSupplier get, Consumer<Boolean> set) {
        rows.add(toggle(name, get, set));
        rows.add(action(() -> "  styl: " + BikiClientFeatures.styleName(kind).toLowerCase(), () -> BikiClientFeatures.nextStyle(kind)));
        rows.add(action(() -> "  głośność: " + BikiClientFeatures.volumePercent(kind) + "%", () -> BikiClientFeatures.nextVolume(kind)));
    }

    @Override protected void init() {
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
                action(() -> "Koło emotek (V)", () -> client.setScreen(new BikiWheelScreen())));
        List<Row> fps = List.of(
                toggle("FPS Boost", () -> BikiModClient.performanceEnabled, BikiModClient::setPerformanceEnabled),
                action(() -> "8 chunków, bez limitu", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.LOW)));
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

    @Override public void tick() { intro = Math.min(1f, intro + 0.2f); }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        BikiClientFeatures.volumePercent(BikiClientFeatures.HIT); // makes sure saved settings are loaded
        c.fill(0, 0, width, height, 0xB0070412);
        int count = Math.max(2, Math.min(categories.size(), (width - GAP) / 118));
        int w = Math.min(130, (width - GAP * (count + 1)) / count);
        int left = (width - (count * w + (count - 1) * GAP)) / 2;
        int[] heights = new int[count];
        int slide = (int) ((1f - intro) * 14);
        boxes.clear();
        for (Category category : categories) {
            int column = 0;
            for (int i = 1; i < count; i++) if (heights[i] < heights[column]) column = i;
            int x = left + column * (w + GAP), y = TOP + heights[column] - scroll + slide;
            int h = HEAD + category.rows().size() * ROW + 3;
            c.fill(x, y, x + w, y + h, 0xF0120D1E);
            c.fill(x, y, x + w, y + 2, category.color());
            c.drawCenteredTextWithShadow(textRenderer, Text.literal(category.name()), x + w / 2, y + 7, 0xFFFFFFFF);
            int ry = y + HEAD;
            for (Row row : category.rows()) {
                boolean on = row.on() != null && row.on().getAsBoolean();
                boolean hover = mx >= x && mx < x + w && my >= ry && my < ry + ROW && my >= TOP - 4;
                if (on) c.fill(x + 2, ry, x + w - 2, ry + ROW - 1, (category.color() & 0x00FFFFFF) | 0x55000000);
                if (hover) c.fill(x + 2, ry, x + w - 2, ry + ROW - 1, 0x33FFFFFF);
                if (on) c.fill(x + 2, ry, x + 4, ry + ROW - 1, category.color());
                c.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(row.label().get(), w - 12)), x + 8, ry + 4,
                        row.on() == null || on ? 0xFFF5ECFF : 0xFF9D8FB5);
                boxes.add(new Box(row, x, ry, w));
                ry += ROW;
            }
            heights[column] += h + GAP;
        }
        int tallest = 0;
        for (int h : heights) tallest = Math.max(tallest, h);
        maxScroll = Math.max(0, TOP + tallest - height + 4);
        scroll = Math.min(scroll, maxScroll);
        c.fill(0, 0, width, TOP - 6, 0xF00D0917);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("BIKI CLIENT   •   FPS " + client.getCurrentFps()), width / 2, 10, 0xFFE9D9FF);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || my < TOP - 6) return false;
        for (Box box : boxes) {
            if (mx >= box.x() && mx < box.x() + box.w() && my >= box.y() && my < box.y() + ROW) {
                BikiClientFeatures.click(client);
                box.row().click().run();
                return true;
            }
        }
        return false;
    }
    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (vertical * 24)));
        return true;
    }
    @Override public boolean shouldPause() { return false; }
}
