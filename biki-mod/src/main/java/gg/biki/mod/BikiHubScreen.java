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

/** Mod menu: a wide window with tabs, search and one tile per feature (switch at the bottom, options above it). */
public final class BikiHubScreen extends Screen {
    private record Row(Supplier<String> label, BooleanSupplier on, Runnable click) {}
    /** on == null means the tile has no switch: its bottom button runs the action. */
    private record Module(String tab, String name, String[] icon, BooleanSupplier on, Runnable click, String button, List<Row> options, net.minecraft.item.ItemStack item) {}
    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private static final String[] TABS = {"Wszystko", "HUD", "PvP", "Gra", "Wygląd", "Dźwięki", "Inne"};
    private static final int GAP = 6, CARD_H = 76, HEADER = 50;
    private static final int GREEN = 0xFF2E9E5B, GREEN_HOVER = 0xFF37B96C, RED = 0xFF8E2F45, RED_HOVER = 0xFFAA3953;
    private static int tab;
    private final List<Module> modules = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private Module open;
    private TextFieldWidget search;
    private int scroll, maxScroll, px, py, pw, ph;
    private float intro;

    public BikiHubScreen() { super(Text.literal("Ziple Client")); }

    /** Smoke test only: shows the options of one tile. */
    void debugOpen(String name) { open = modules.stream().filter(m -> m.name().equals(name)).findFirst().orElse(null); }

    private static void flip(BooleanSupplier get, Consumer<Boolean> set) {
        set.accept(!get.getAsBoolean());
        if (BikiModClient.config != null) BikiModClient.config.save();
        BikiClientFeatures.save();
    }
    private void module(String tabName, String name, String[] icon, BooleanSupplier get, Consumer<Boolean> set, Row... options) {
        modules.add(new Module(tabName, name, icon, get, () -> flip(get, set), null, List.of(options), null));
    }
    private void button(String tabName, String name, String[] icon, String label, Runnable run, Row... options) {
        modules.add(new Module(tabName, name, icon, null, run, label, List.of(options), null));
    }
    /** The picture of a tile: the game's own item for the small HUDs, pixel art for the rest. */
    private void picture(DrawContext c, Module m, int cx, int y, int color) {
        if (m.item() == null) { Ui.icon(c, m.icon(), cx - 9, y, 2, color); return; }
        c.getMatrices().push();
        c.getMatrices().translate(cx - 10, y - 1, 0);
        c.getMatrices().scale(1.25f, 1.25f, 1);
        c.drawItem(m.item(), 0, 0);
        c.getMatrices().pop();
    }
    private static Row action(Supplier<String> name, Runnable run) { return new Row(name, null, run); }
    private static Row[] sound(int kind) {
        return new Row[]{
                action(() -> "Dźwięk: " + BikiClientFeatures.styleName(kind), () -> BikiClientFeatures.nextStyle(kind)),
                action(() -> "Głośność: " + BikiClientFeatures.volumePercent(kind) + "%", () -> BikiClientFeatures.nextVolume(kind)),
                action(() -> "Wysokość: " + BikiClientFeatures.pitchPercent(kind) + "%", () -> BikiClientFeatures.nextPitch(kind)),
                action(() -> "Posłuchaj", () -> BikiClientFeatures.preview(kind))};
    }

    @Override protected void init() {
        pw = Math.min(width - 16, 470);
        ph = Math.min(height - 16, 270);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        String old = search == null ? "" : search.getText();
        search = new TextFieldWidget(textRenderer, px + pw - 146, py + 12, 84, 12, Text.literal("Szukaj"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Szukaj..."));
        search.setText(old);
        search.setChangedListener(v -> { scroll = 0; open = null; });
        addDrawableChild(search);

        BikiClientFeatures.volumePercent(BikiClientFeatures.HIT); // makes sure saved settings are loaded
        BikiConfig cfg = BikiModClient.config;
        Row move = action(() -> "Przesuń elementy HUD", () -> client.setScreen(new BikiHudEditorScreen()));
        modules.clear();
        button("HUD", "Zestaw PvP", Ui.SWORD, "WŁĄCZ", BikiHuds::presetPvp);
        button("HUD", "Zestaw Survival", Ui.BLOCK, "WŁĄCZ", BikiHuds::presetSurvival);
        button("HUD", "Schowaj małe", Ui.CLOSE, "WYŁĄCZ", () -> BikiHuds.preset());
        module("HUD", "Cały HUD", Ui.HUD, () -> BikiModClient.hudEnabled, BikiModClient::setHudEnabled, move);
        module("HUD", "Licznik FPS", Ui.FPS, () -> cfg.fpsShown, v -> cfg.fpsShown = v, move);
        module("HUD", "Ping", Ui.PING, () -> cfg.pingShown, v -> cfg.pingShown = v, move);
        module("HUD", "Kordy", Ui.PIN, () -> cfg.coordsShown, v -> cfg.coordsShown = v, move);
        module("HUD", "Zegar", Ui.GEAR, () -> cfg.clockShown, v -> cfg.clockShown = v);
        module("HUD", "Prędkość", Ui.RUN, () -> cfg.speedShown, v -> cfg.speedShown = v);
        module("HUD", "Biom", Ui.GLOBE, () -> cfg.biomeShown, v -> cfg.biomeShown = v);
        module("PvP", "Combo", Ui.SWORD, () -> cfg.comboShown, v -> cfg.comboShown = v);
        module("PvP", "Niski ogień", Ui.FPS, () -> cfg.lowFire, v -> cfg.lowFire = v);
        module("Inne", "Bez deszczu", Ui.CROSS, () -> cfg.noRain, v -> cfg.noRain = v);
        module("HUD", "EQ gracza", Ui.ARMOR, () -> cfg.armorShown, v -> cfg.armorShown = v,
                action(() -> "Plecak: " + (cfg.eqBackpack ? "pokazany" : "ukryty"), () -> { cfg.eqBackpack = !cfg.eqBackpack; cfg.save(); }), move);
        module("HUD", "Efekty mikstur", Ui.POTION, () -> cfg.effectsShown, v -> cfg.effectsShown = v, move);
        module("PvP", "Keystrokes", Ui.KEYS, () -> BikiModClient.keystrokesEnabled, BikiModClient::setKeystrokesEnabled, move);
        module("PvP", "Licznik CPS", Ui.CLICK, () -> BikiModClient.cpsEnabled, BikiModClient::setCpsEnabled);
        module("PvP", "Celownik", Ui.CROSS, () -> BikiModClient.customCrosshairEnabled, BikiModClient::setCustomCrosshairEnabled,
                action(() -> "Kształt: " + BikiCrosshair.shapeName(), BikiCrosshair::nextShape),
                action(() -> "Kolor: " + BikiCrosshair.colorName(), BikiCrosshair::nextColor),
                action(() -> "Rozmiar: " + cfg.crossSize, BikiCrosshair::nextSize), move);
        module("PvP", "Auto sprint", Ui.RUN, () -> cfg.autoSprint, v -> cfg.autoSprint = v);
        module("PvP", "Zoom (C)", Ui.ZOOM, () -> cfg.zoomEnabled, v -> cfg.zoomEnabled = v,
                action(() -> "Przybliżenie: x" + cfg.zoomLevel, () -> { cfg.zoomLevel = cfg.zoomLevel >= 8 ? 2 : cfg.zoomLevel + 1; cfg.save(); }));
        module("PvP", "Obramówka bloku", Ui.BLOCK, () -> cfg.blockOverlay, v -> cfg.blockOverlay = v);
        module("PvP", "TNT timer", Ui.TNT, () -> cfg.tntTimer, v -> cfg.tntTimer = v);
        module("PvP", "Kamera 360", Ui.GLOBE, () -> cfg.freeLook, v -> cfg.freeLook = v,
                action(() -> "Przytrzymaj lewy ALT", () -> {}));
        button("Wygląd", "Styl HUD", Ui.SLIDERS, "ZMIEŃ KOLOR", BikiTheme::nextColor,
                action(() -> "Ramka: " + BikiTheme.styleName(), BikiTheme::nextStyle),
                action(() -> "Kolor: " + BikiTheme.colorName(), BikiTheme::nextColor),
                action(() -> "Tło: " + BikiTheme.background() + "%", BikiTheme::nextBackground),
                action(() -> "Rozmiar: " + BikiTheme.size() + "%", BikiTheme::nextSize), move);
        module("PvP", "Hitboxy", Ui.BLOCK, () -> BikiClientFeatures.hitboxes, v -> BikiClientFeatures.hitboxes = v);
        module("Wygląd", "Logo w nicku", Ui.TAG, () -> BikiModClient.showLogo, BikiModClient::setShowLogo);
        button("Wygląd", "Maska", Ui.TAG, "ZMIEŃ", BikiMasks::next, action(() -> "Maska: " + BikiMasks.name(), BikiMasks::next));
        button("Wygląd", "Emotki", Ui.EMOTE, "OTWÓRZ", () -> client.setScreen(new BikiEmotesScreen()));
        button("Wygląd", "Koło (V)", Ui.GLOBE, "OTWÓRZ", () -> client.setScreen(new BikiWheelScreen()));
        module("Dźwięki", "Bicie", Ui.SWORD, () -> BikiClientFeatures.hitSounds, v -> BikiClientFeatures.hitSounds = v, sound(BikiClientFeatures.HIT));
        module("Dźwięki", "Stawianie", Ui.BLOCK, () -> BikiClientFeatures.placeSounds, v -> BikiClientFeatures.placeSounds = v, sound(BikiClientFeatures.PLACE));
        module("Dźwięki", "Niszczenie", Ui.TNT, () -> BikiClientFeatures.breakSounds, v -> BikiClientFeatures.breakSounds = v, sound(BikiClientFeatures.BREAK));
        module("Dźwięki", "Klawiatura", Ui.KEYS, () -> BikiClientFeatures.keyboardSounds, v -> BikiClientFeatures.keyboardSounds = v, sound(BikiClientFeatures.KEY));
        module("Dźwięki", "Klik w menu", Ui.CLICK, () -> BikiClientFeatures.mouseSounds, v -> BikiClientFeatures.mouseSounds = v);
        module("Inne", "Słaby PC", Ui.FPS, () -> cfg.potato(), v -> BikiModClient.applyPerformancePreset(v ? BikiPerformance.Preset.POTATO : BikiPerformance.Preset.LOW),
                action(() -> "4 chunki, bez cząsteczek i ozdób", () -> {}));
        module("Inne", "FPS Boost", Ui.FPS, () -> BikiModClient.performanceEnabled, BikiModClient::setPerformanceEnabled,
                action(() -> "Profil: MAX FPS (najszybciej)", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.MAX)),
                action(() -> "Profil: dużo FPS", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.LOW)),
                action(() -> "Profil: ładnie", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.QUALITY)));
        module("Inne", "Bez cząsteczek", Ui.FPS, () -> cfg.noParticles, v -> cfg.noParticles = v);
        module("Inne", "Ukryj dalekie", Ui.ZOOM, () -> cfg.hideFarItems, v -> cfg.hideFarItems = v);
        for (BikiHuds.Chip chip : BikiHuds.all()) {
            modules.add(new Module(chip.group, chip.name, Ui.HUD, chip::on, () -> BikiHuds.set(chip, !chip.on()), null, List.of(), chip.icon));
        }
        button("Inne", "Spotify", Ui.NOTE, "PLAY / PAUZA", BikiClientFeatures::spotifyPlayPause,
                action(() -> "Następny utwór", BikiClientFeatures::spotifyNext),
                action(() -> "Poprzedni utwór", BikiClientFeatures::spotifyPrevious));
        if (open != null) {
            String name = open.name();
            open = modules.stream().filter(m -> m.name().equals(name)).findFirst().orElse(null);
        }
    }

    @Override public void tick() { intro = Math.min(1f, intro + 0.25f); }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    private void center(DrawContext c, String text, int cx, int y, int color) {
        c.drawText(textRenderer, Text.literal(text), cx - textRenderer.getWidth(text) / 2, y, color, false);
    }
    /** A clickable rounded button; returns nothing, remembers its place for the mouse. */
    private void press(DrawContext c, int mx, int my, int x, int y, int w, int h, String label, int color, int hover, Runnable run) {
        Ui.round(c, x, y, w, h, 4, Ui.inside(mx, my, x, y, w, h) ? hover : color);
        center(c, textRenderer.trimToWidth(label, w - 4), x + w / 2, y + (h - 7) / 2, Ui.TEXT);
        hits.add(new Hit(x, y, w, h, run));
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        hits.clear();
        int slide = (int) ((1f - intro) * 10);
        c.fill(0, 0, width, height, 0x70000000);
        Ui.round(c, px - 1, py - 1 + slide, pw + 2, ph + 2, 9, 0xFF273E2F);
        Ui.round(c, px, py + slide, pw, ph, 8, Ui.BG);
        Ui.logo(c, px + 17, py + 17 + slide, 9, 1f);
        c.drawText(textRenderer, Text.literal("Ziple Client"), px + 31, py + 9 + slide, Ui.TEXT, false);
        c.drawText(textRenderer, Text.literal(client.getCurrentFps() + " FPS"), px + 31, py + 19 + slide, Ui.MUTED, false);

        int closeX = px + pw - 28;
        press(c, mx, my, closeX, py + 7, 20, 20, "", Ui.CARD, 0xFF8A2E4A, this::close);
        Ui.icon(c, Ui.CLOSE, closeX + 7, py + 14, 1, Ui.TEXT);
        Ui.round(c, px + pw - 162, py + 7, 130, 20, 5, Ui.CARD);
        Ui.icon(c, Ui.SEARCH, px + pw - 156, py + 14, 1, Ui.MUTED);
        if (pw >= 340) press(c, mx, my, px + pw - 232, py + 7, 66, 20, "Edytuj HUD", Ui.CARD, Ui.CARD_HOVER,
                () -> client.setScreen(new BikiHudEditorScreen()));

        int tx = px + 8;
        for (int i = 0; i < TABS.length; i++) {
            int index = i, w = textRenderer.getWidth(TABS[i]) + 14;
            press(c, mx, my, tx, py + 32, w, 15, TABS[i], i == tab ? Ui.ACCENT : Ui.CARD, i == tab ? Ui.ACCENT : Ui.CARD_HOVER,
                    () -> { tab = index; open = null; scroll = 0; search.setText(""); });
            tx += w + 3;
        }
        c.fill(px + 8, py + HEADER, px + pw - 8, py + HEADER + 1, Ui.LINE);

        if (open != null) renderOptions(c, mx, my); else renderGrid(c, mx, my);
        super.render(c, mx, my, delta);
    }

    private void renderGrid(DrawContext c, int mx, int my) {
        int top = py + HEADER + 5, bottom = py + ph - 6;
        String query = search.getText().toLowerCase(Locale.ROOT).trim();
        List<Module> shown = modules.stream().filter(m -> query.isEmpty()
                ? tab == 0 || m.tab().equals(TABS[tab])
                : m.name().toLowerCase(Locale.ROOT).contains(query) || m.tab().toLowerCase(Locale.ROOT).contains(query)).toList();
        int count = Math.max(3, Math.min(5, (pw - 16 + GAP) / 82));
        int w = (pw - 18 - GAP * (count - 1)) / count;
        int rows = (shown.size() + count - 1) / count;
        maxScroll = Math.max(0, rows * (CARD_H + GAP) - GAP - (bottom - top));
        scroll = Math.min(scroll, maxScroll);
        if (shown.isEmpty()) center(c, "Nic nie znaleziono", px + pw / 2, top + 20, Ui.MUTED);
        c.enableScissor(px + 4, top, px + pw - 4, bottom);
        boolean mouseIn = my >= top && my < bottom;
        for (int i = 0; i < shown.size(); i++) {
            Module m = shown.get(i);
            int x = px + 8 + i % count * (w + GAP), y = top + i / count * (CARD_H + GAP) - scroll;
            if (y + CARD_H < top || y > bottom) continue;
            boolean on = m.on() != null && m.on().getAsBoolean();
            Ui.round(c, x, y, w, CARD_H, 6, mouseIn && Ui.inside(mx, my, x, y, w, CARD_H) ? Ui.CARD_HOVER : Ui.CARD);
            picture(c, m, x + w / 2, y + 8, m.on() == null || on ? Ui.TEXT : Ui.MUTED);
            center(c, textRenderer.trimToWidth(m.name(), w - 6), x + w / 2, y + 32, Ui.TEXT);
            if (!m.options().isEmpty()) {
                boolean over = mouseIn && Ui.inside(mx, my, x + 4, y + 44, w - 8, 13);
                Ui.round(c, x + 4, y + 44, w - 8, 13, 4, over ? Ui.LINE : 0xFF23262D);
                Ui.icon(c, Ui.SLIDERS, x + w / 2 - 25, y + 46, 1, Ui.MUTED);
                c.drawText(textRenderer, Text.literal("OPCJE"), x + w / 2 - 12, y + 47, Ui.MUTED, false);
                if (mouseIn) hits.add(new Hit(x + 4, y + 44, w - 8, 13, () -> open = m));
            }
            String label = m.on() == null ? m.button() : on ? "WŁĄCZONE" : "WYŁĄCZONE";
            int color = m.on() == null ? 0xFF40905B : on ? GREEN : RED;
            int hover = m.on() == null ? Ui.ACCENT : on ? GREEN_HOVER : RED_HOVER;
            Ui.round(c, x + 4, y + CARD_H - 17, w - 8, 13, 4, mouseIn && Ui.inside(mx, my, x + 4, y + CARD_H - 17, w - 8, 13) ? hover : color);
            center(c, textRenderer.trimToWidth(label, w - 10), x + w / 2, y + CARD_H - 14, Ui.TEXT);
            if (mouseIn) hits.add(new Hit(x + 4, y + CARD_H - 17, w - 8, 13, m.click()));
        }
        c.disableScissor();
        if (maxScroll > 0) {
            int view = bottom - top, bar = Math.max(20, view * view / (view + maxScroll));
            Ui.round(c, px + pw - 6, top + (view - bar) * scroll / maxScroll, 3, bar, 1, Ui.ACCENT);
        }
    }

    private void renderOptions(DrawContext c, int mx, int my) {
        int x = px + pw / 2 - 110, y = py + HEADER + 10;
        press(c, mx, my, px + 10, y, 50, 16, "< Wróć", Ui.CARD, Ui.CARD_HOVER, () -> open = null);
        picture(c, open, px + pw / 2, y, Ui.TEXT);
        center(c, open.name(), px + pw / 2, y + 24, Ui.TEXT);
        y += 38;
        if (open.on() != null) {
            boolean on = open.on().getAsBoolean();
            press(c, mx, my, x, y, 220, 16, on ? "WŁĄCZONE" : "WYŁĄCZONE", on ? GREEN : RED, on ? GREEN_HOVER : RED_HOVER, open.click());
            y += 19;
        } else {
            press(c, mx, my, x, y, 220, 16, open.button(), 0xFF40905B, Ui.ACCENT, open.click());
            y += 19;
        }
        for (Row row : open.options()) {
            press(c, mx, my, x, y, 220, 16, row.label().get(), Ui.CARD, Ui.CARD_HOVER, row.click());
            y += 19;
        }
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Hit hit : hits) {
                if (Ui.inside(mx, my, hit.x(), hit.y(), hit.w(), hit.h())) {
                    BikiClientFeatures.click(client);
                    hit.run().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 256 && open != null) { open = null; return true; }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (vertical * 24)));
        return true;
    }
    @Override public boolean shouldPause() { return false; }
}
