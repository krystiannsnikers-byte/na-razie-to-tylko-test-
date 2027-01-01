package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Mod menu: one compact window, category pills on top and a grid of tiles with our own icons. */
public final class BikiHubScreen extends Screen {
    private record Row(Supplier<String> label, BooleanSupplier on, Runnable click) {}
    /** on == null means the tile has no switch: its bottom button runs the action. */
    private record Module(String tab, String name, BooleanSupplier on, Runnable click, String button, List<Row> options, Identifier icon, String about) {}
    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private static final String[] TABS = {"Wszystko", "HUD", "PvP", "Gra", "Wygląd", "Dźwięki", "Inne"};
    private static final int TILE_W = 66, TILE_H = 58, HEADER = 46;
    /** Smoke test: how long the window takes to draw. */
    static long spent;
    static int frames;
    private static final int GREEN = 0xFF2E9E5B, GREEN_HOVER = 0xFF37B96C, RED = 0xFF8E2F45, RED_HOVER = 0xFFAA3953;
    private static int tab;
    private final List<Module> modules = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private Module open;
    private Module hover;
    private TextFieldWidget search;
    private int scroll, maxScroll, px, py, pw, ph;
    private float intro;
    /** The key being changed right now; the next key pressed becomes it. */
    private KeyBinding binding;

    public BikiHubScreen() { super(Text.literal("Ziple Client")); }

    /** Smoke test only: shows the options of one tile. */
    void debugOpen(String name) { open = modules.stream().filter(m -> m.name().equals(name)).findFirst().orElse(null); }

    private static void flip(BooleanSupplier get, Consumer<Boolean> set) {
        set.accept(!get.getAsBoolean());
        if (BikiModClient.config != null) BikiModClient.config.save();
        BikiClientFeatures.save();
    }
    private void module(String tabName, String name, String about, BooleanSupplier get, Consumer<Boolean> set, Row... options) {
        modules.add(new Module(tabName, name, get, () -> flip(get, set), null, List.of(options), icon(slug(name)), about));
    }
    private void button(String tabName, String name, String about, String label, Runnable run, Row... options) {
        modules.add(new Module(tabName, name, null, run, label, List.of(options), icon(slug(name)), about));
    }
    /** File name of a tile's picture: the feature's name without Polish letters and signs. */
    private static String slug(String name) {
        String plain = java.text.Normalizer.normalize(name.toLowerCase(Locale.ROOT).replace('ł', 'l'), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return plain.replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    }
    private static Identifier icon(String key) { return Identifier.of("biki_mod", "textures/gui/icons/" + key + ".png"); }
    /** One of our 64 pixel icons at the given size; dimmed when the feature is off. */
    private static void picture(DrawContext c, Identifier icon, int x, int y, int size, boolean lit) {
        c.draw(); // boxes waiting in the batch must be on screen before the picture
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(size / 64f, size / 64f, 1);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        float v = lit ? 1f : 0.5f;
        c.setShaderColor(v, v, v, 1f);
        c.drawTexture(icon, 0, 0, 0f, 0f, 64, 64, 64, 64);
        c.setShaderColor(1f, 1f, 1f, 1f);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        c.getMatrices().pop();
    }
    private static Row action(Supplier<String> name, Runnable run) { return new Row(name, null, run); }
    private static Row sizeRow(String id) {
        return action(() -> "Rozmiar: " + Math.round(BikiHud.size(id) * 100) + "%", () -> BikiHud.nextSize(id));
    }
    private static String keyName(KeyBinding key) { return key.getBoundKeyLocalizedText().getString(); }
    /** The button that changes a key, with a warning when something else already uses it. */
    private Row keyRow(KeyBinding key) {
        return action(() -> {
            if (binding == key) return "Naciśnij klawisz (Esc anuluje)";
            boolean taken = java.util.Arrays.stream(client.options.allKeys)
                    .anyMatch(o -> o != key && !key.isUnbound() && !o.getTranslationKey().equals("key.saveToolbarActivator") && o.getBoundKeyTranslationKey().equals(key.getBoundKeyTranslationKey()));
            return "Klawisz: " + keyName(key) + (taken ? " (zajęty!)" : "");
        }, () -> { binding = key; setFocused(null); search.setFocused(false); });
    }
    private void bind(InputUtil.Key key) {
        binding.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        client.options.write();
        binding = null;
        clearAndInit(); // the tiles show the key's name
    }
    private static Row[] sound(int kind) {
        return new Row[]{
                action(() -> "Dźwięk: " + BikiClientFeatures.styleName(kind), () -> BikiClientFeatures.nextStyle(kind)),
                action(() -> "Głośność: " + BikiClientFeatures.volumePercent(kind) + "%", () -> BikiClientFeatures.nextVolume(kind)),
                action(() -> "Wysokość: " + BikiClientFeatures.pitchPercent(kind) + "%", () -> BikiClientFeatures.nextPitch(kind)),
                action(() -> "Posłuchaj", () -> BikiClientFeatures.preview(kind))};
    }

    @Override protected void init() {
        pw = Math.min(width - 16, 356);
        ph = Math.min(height - 16, 232);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        String old = search == null ? "" : search.getText();
        search = new TextFieldWidget(textRenderer, px + pw - 112, py + 10, 74, 12, Text.literal("Szukaj"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Szukaj..."));
        search.setText(old);
        search.setChangedListener(v -> scroll = 0);
        addDrawableChild(search);

        BikiClientFeatures.volumePercent(BikiClientFeatures.HIT); // makes sure saved settings are loaded
        BikiConfig cfg = BikiModClient.config;
        Row move = action(() -> "Przesuń i zmień rozmiar", () -> client.setScreen(new BikiHudEditorScreen()));
        modules.clear();
        // ---- PvP
        module("PvP", "Licznik CPS", "Kliknięcia na sekundę", () -> BikiModClient.cpsEnabled, v -> {
            BikiModClient.setCpsEnabled(v);
            for (BikiHuds.Chip chip : BikiHuds.all()) if (chip.id.startsWith("cps")) BikiHuds.set(chip, v);
        });
        module("PvP", "Keystrokes", "WSAD, spacja i mysz", () -> BikiModClient.keystrokesEnabled, BikiModClient::setKeystrokesEnabled, sizeRow("keys"), move);
        module("PvP", "Auto sprint", "Stały sprint", () -> cfg.autoSprint, v -> cfg.autoSprint = v);
        module("PvP", "Skradanie", "Skradanie bez trzymania", () -> client.options.getSneakToggled().getValue(),
                v -> { client.options.getSneakToggled().setValue(v); client.options.write(); });
        module("PvP", "Stan zbroi", "Zbroja, miecz i ich zużycie", () -> cfg.armorShown, v -> cfg.armorShown = v,
                sizeRow("eq"), move);
        module("PvP", "Ekwipunek", "Cały plecak na ekranie", () -> cfg.invShown, v -> cfg.invShown = v, sizeRow("inv"), move);
        module("PvP", "Efekty mikstur", "Ikony efektów i czas", () -> cfg.effectsShown, v -> cfg.effectsShown = v, sizeRow("effects"), move);
        module("PvP", "Hitboxy", "Ramki wokół postaci", () -> BikiClientFeatures.hitboxes, v -> BikiClientFeatures.hitboxes = v);
        button("PvP", "Kolor trafienia", "Błysk trafionego gracza", "ZMIEŃ", BikiExtras::nextHitColor,
                action(() -> "Kolor: " + BikiExtras.hitColorName(), BikiExtras::nextHitColor));
        module("PvP", "Celownik", "Własny celownik", () -> BikiModClient.customCrosshairEnabled, BikiModClient::setCustomCrosshairEnabled,
                action(() -> "Kształt: " + BikiCrosshair.shapeName(), BikiCrosshair::nextShape),
                action(() -> "Kolor: " + BikiCrosshair.colorName(), BikiCrosshair::nextColor),
                action(() -> "Rozmiar: " + cfg.crossSize, BikiCrosshair::nextSize), move);
        module("PvP", "Kamera 360", "Trzymaj " + keyName(BikiModClient.lookKey()) + ", idziesz tylko w przód", () -> cfg.freeLook, v -> cfg.freeLook = v,
                keyRow(BikiModClient.lookKey()));
        module("PvP", "Combo", "Długość serii uderzeń", () -> cfg.comboShown, v -> cfg.comboShown = v);
        module("PvP", "TNT timer", "Czas do wybuchu", () -> cfg.tntTimer, v -> cfg.tntTimer = v);
        module("PvP", "Ramka bloku", "Ramka celowanego bloku", () -> cfg.blockOverlay, v -> cfg.blockOverlay = v);
        for (BikiHuds.Chip chip : BikiHuds.all()) {
            if (chip.id.startsWith("cps")) continue;
            modules.add(new Module(chip.group, chip.name, chip::on, () -> BikiHuds.set(chip, !chip.on()), null, List.of(sizeRow(chip.id), move), icon(chip.id), "Licznik na ekranie"));
        }
        // ---- normal game and FPS
        module("Gra", "Licznik FPS", "Klatki na sekundę", () -> cfg.fpsShown, v -> cfg.fpsShown = v, sizeRow("info"), move);
        module("Gra", "Ping", "Opóźnienie serwera", () -> cfg.pingShown, v -> cfg.pingShown = v, sizeRow("info"), move);
        module("Gra", "Kordy", "XYZ oraz N S E W", () -> cfg.coordsShown, v -> cfg.coordsShown = v, sizeRow("info"), move);
        module("Gra", "Waypointy", "B zapisuje punkt", () -> cfg.waypoints, v -> cfg.waypoints = v,
                action(() -> "Zapisz tutaj (" + BikiExtras.points().size() + ")", BikiExtras::addPoint),
                action(() -> "Usuń najbliższy", BikiExtras::removeNearest),
                action(() -> "Usuń wszystkie", BikiExtras::removeAll));
        module("Gra", "Jasność", "Widać w jaskiniach", () -> cfg.fullbright, v -> cfg.fullbright = v);
        button("Gra", "Pora dnia", "Tylko u Ciebie", "ZMIEŃ", BikiExtras::nextTime,
                action(() -> "Pora: " + BikiExtras.timeName(), BikiExtras::nextTime));
        module("Gra", "Zegar", "Prawdziwa godzina", () -> cfg.clockShown, v -> cfg.clockShown = v);
        module("Gra", "Zoom", "Trzymaj " + keyName(BikiModClient.zoomKey()), () -> cfg.zoomEnabled, v -> cfg.zoomEnabled = v,
                keyRow(BikiModClient.zoomKey()),
                action(() -> "Przybliżenie: x" + cfg.zoomLevel, () -> { cfg.zoomLevel = cfg.zoomLevel >= 8 ? 2 : cfg.zoomLevel + 1; cfg.save(); }));
        module("Gra", "Prędkość", "Metry na sekundę", () -> cfg.speedShown, v -> cfg.speedShown = v);
        module("Gra", "Biom", "Gdzie jesteś", () -> cfg.biomeShown, v -> cfg.biomeShown = v);
        module("Inne", "FPS Boost", "Więcej klatek", () -> BikiModClient.performanceEnabled, BikiModClient::setPerformanceEnabled,
                action(() -> "Profil: MAX FPS", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.MAX)),
                action(() -> "Profil: dużo FPS", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.LOW)),
                action(() -> "Profil: ładnie", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.QUALITY)));
        module("Inne", "Słaby PC", "4 chunki, bez ozdób", () -> cfg.potato(), v -> BikiModClient.applyPerformancePreset(v ? BikiPerformance.Preset.POTATO : BikiPerformance.Preset.LOW));
        module("Inne", "Bez cząsteczek", "Mniej efektów", () -> cfg.noParticles, v -> cfg.noParticles = v);
        module("Inne", "Ukryj dalekie", "Dalekie przedmioty znikają", () -> cfg.hideFarItems, v -> cfg.hideFarItems = v);
        module("Inne", "Bez deszczu", "Czyste niebo", () -> cfg.noRain, v -> cfg.noRain = v);
        // ---- looks
        module("Wygląd", "Logo w rogu", "Także przy skrzynce", () -> cfg.cornerLogo, v -> cfg.cornerLogo = v);
        module("Wygląd", "Leżące itemy", "Item physics", () -> cfg.itemPhysics, v -> cfg.itemPhysics = v);
        module("Wygląd", "Niski ogień", "Płomienie nie zasłaniają", () -> cfg.lowFire, v -> cfg.lowFire = v);
        button("Wygląd", "Tablica", "Ramka po prawej", "ZMIEŃ", () -> { cfg.scoreboard = (cfg.scoreboard + 1) % 3; cfg.save(); },
                action(() -> "Teraz: " + new String[]{"zwykła", "mała", "ukryta"}[Math.floorMod(cfg.scoreboard, 3)], () -> { cfg.scoreboard = (cfg.scoreboard + 1) % 3; cfg.save(); }));
        module("Wygląd", "Ukryj bossbar", "Pasek bossa na górze", () -> cfg.hideBossbar, v -> cfg.hideBossbar = v);
        module("Wygląd", "Łączenie czatu", "Powtórki jako (x3)", () -> cfg.chatStack, v -> cfg.chatStack = v);
        module("Wygląd", "Czat bez tła", "Czystszy czat", () -> client.options.getTextBackgroundOpacity().getValue() < 0.01,
                v -> { client.options.getTextBackgroundOpacity().setValue(v ? 0.0 : 0.5); client.options.write(); });
        button("Wygląd", "Nick nad głową", "Serca przy nickach", "ZMIEŃ", () -> { cfg.nickHearts = !cfg.nickHearts; cfg.save(); },
                action(() -> "Serca innych: " + (cfg.nickHearts ? "tak" : "nie"), () -> { cfg.nickHearts = !cfg.nickHearts; cfg.save(); }),
                action(() -> "Mój nick: " + (cfg.ownNick ? "tak" : "nie"), () -> { cfg.ownNick = !cfg.ownNick; cfg.save(); }));
        module("Wygląd", "Tęczowy HUD", "Kolor płynnie się zmienia", () -> cfg.rainbow, v -> { cfg.rainbow = v; if (!v) BikiTheme.apply(); });
        button("Wygląd", "Ślad za tobą", "Cząsteczki przy biegu", "ZMIEŃ", BikiExtras::nextTrail,
                action(() -> "Ślad: " + BikiExtras.trailName(), BikiExtras::nextTrail));
        button("Wygląd", "Kolor ramki", "Ramka bloku i łóżka", "ZMIEŃ", BikiOutline::nextColor,
                action(() -> "Ramka: " + BikiOutline.colorName(), BikiOutline::nextColor));
        module("PvP", "Puls życia", "Nasz: przy 3 sercach", () -> cfg.lowHpPulse, v -> cfg.lowHpPulse = v);
        module("PvP", "Alarm zbroi", "Nasz: zbroja pęka", () -> cfg.armorAlarm, v -> cfg.armorAlarm = v);
        module("Wygląd", "Cały HUD", "Wszystko na ekranie", () -> BikiModClient.hudEnabled, BikiModClient::setHudEnabled, move);
        button("Wygląd", "Styl HUD", "Kolory i rozmiar", "ZMIEŃ", BikiTheme::nextColor,
                action(() -> "Ramka: " + BikiTheme.styleName(), BikiTheme::nextStyle),
                action(() -> "Kolor: " + BikiTheme.colorName(), BikiTheme::nextColor),
                action(() -> "Tło: " + BikiTheme.background() + "%", BikiTheme::nextBackground),
                action(() -> "Rozmiar: " + BikiTheme.size() + "%", BikiTheme::nextSize), move);
        button("Wygląd", "Maska", "Szafa: maski", "ZMIEŃ", BikiMasks::next, action(() -> "Maska: " + BikiMasks.name(), BikiMasks::next));
        button("Wygląd", "Emotki", "Szafa: tańce", "OTWÓRZ", () -> client.setScreen(new BikiEmotesScreen()));
        button("Wygląd", "Koło (V)", "Koło emotek", "OTWÓRZ", () -> client.setScreen(new BikiWheelScreen()));
        // ---- sounds
        module("Dźwięki", "Bicie", "Własny dźwięk ciosu", () -> BikiClientFeatures.hitSounds, v -> BikiClientFeatures.hitSounds = v, sound(BikiClientFeatures.HIT));
        module("Dźwięki", "Stawianie", "Dźwięk stawiania", () -> BikiClientFeatures.placeSounds, v -> BikiClientFeatures.placeSounds = v, sound(BikiClientFeatures.PLACE));
        module("Dźwięki", "Niszczenie", "Dźwięk niszczenia", () -> BikiClientFeatures.breakSounds, v -> BikiClientFeatures.breakSounds = v, sound(BikiClientFeatures.BREAK));
        module("Dźwięki", "Klawiatura", "Klik klawiszy", () -> BikiClientFeatures.keyboardSounds, v -> BikiClientFeatures.keyboardSounds = v, sound(BikiClientFeatures.KEY));
        module("Dźwięki", "Klik w menu", "Klik w menu", () -> BikiClientFeatures.mouseSounds, v -> BikiClientFeatures.mouseSounds = v);
        button("Gra", "Piosenki", "Szukaj w Spotify", "OTWÓRZ", () -> client.setScreen(new BikiSongScreen()));
        button("Dźwięki", "Spotify", "Sterowanie muzyką", "PLAY / PAUZA", BikiClientFeatures::spotifyPlayPause,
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

    @SuppressWarnings("deprecation")
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        long start = System.nanoTime();
        c.draw(() -> window(c, mx, my));
        super.render(c, mx, my, delta);
        if (hover != null) c.drawTooltip(textRenderer, Text.literal(hover.about()), mx, my);
        spent += System.nanoTime() - start;
        frames++;
    }

    private void window(DrawContext c, int mx, int my) {
        hits.clear();
        hover = null;
        c.getMatrices().push();
        c.getMatrices().translate(0f, (1f - intro) * 10f, 0f);
        c.fill(0, -10, width, height, 0x60000000);
        Ui.round(c, px - 1, py - 1, pw + 2, ph + 2, 9, 0xFF2E7A4C);
        Ui.round(c, px, py, pw, ph, 8, 0xFA101C15);
        Ui.logo(c, px + 14, py + 15, 7, 1f);
        c.drawTextWithShadow(textRenderer, Text.literal("Ziple Client"), px + 26, py + 11, Ui.ACCENT);
        Ui.round(c, px + pw - 128, py + 5, 98, 20, 6, 0xFF0A130E);
        Ui.icon(c, Ui.SEARCH, px + pw - 123, py + 11, 1, Ui.MUTED);
        boolean closing = Ui.inside(mx, my, px + pw - 26, py + 5, 20, 20);
        Ui.round(c, px + pw - 26, py + 5, 20, 20, 6, closing ? 0xFF8A2E4A : 0xFF1C2E23);
        Ui.icon(c, Ui.CLOSE, px + pw - 19, py + 12, 1, Ui.TEXT);
        hits.add(new Hit(px + pw - 26, py + 5, 20, 20, this::close));

        int tx = px + 6, gap = 3;
        int free = pw - 12 - gap * (TABS.length - 1);
        for (String t : TABS) free -= textRenderer.getWidth(t) * 3 / 4;
        int pad = Math.max(2, free / TABS.length);
        for (int i = 0; i < TABS.length; i++) {
            int index = i, w = textRenderer.getWidth(TABS[i]) * 3 / 4 + pad;
            boolean over = Ui.inside(mx, my, tx, py + 29, w, 13);
            Ui.round(c, tx, py + 29, w, 13, 6, i == tab ? Ui.ACCENT : over ? 0xFF2A4234 : 0xFF1A2A20);
            small(c, TABS[i], tx + pad / 2, py + 33, i == tab ? 0xFF07140C : Ui.TEXT, w);
            hits.add(new Hit(tx, py + 29, w, 13, () -> { tab = index; open = null; binding = null; scroll = 0; search.setText(""); }));
            tx += w + gap;
        }
        if (open != null) options(c, mx, my); else grid(c, mx, my);
        c.getMatrices().pop();
    }

    /** Text at three quarters of the size, cut to the given width. */
    private void small(DrawContext c, String text, int x, int y, int color, int max) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(0.75f, 0.75f, 1);
        c.drawText(textRenderer, Text.literal(textRenderer.trimToWidth(text, (int) (max / 0.75f) + 1)), 0, 0, color, false);
        c.getMatrices().pop();
    }
    private void smallCentre(DrawContext c, String text, int cx, int y, int color, int max) {
        small(c, text, cx - Math.min(max, textRenderer.getWidth(text) * 3 / 4) / 2, y, color, max);
    }

    private void grid(DrawContext c, int mx, int my) {
        int left = px + 6, top = py + HEADER, right = px + pw - 8, bottom = py + ph - 5;
        String query = search.getText().toLowerCase(Locale.ROOT).trim();
        List<Module> shown = modules.stream().filter(m -> query.isEmpty()
                ? tab == 0 || m.tab().equals(TABS[tab])
                : m.name().toLowerCase(Locale.ROOT).contains(query) || m.tab().toLowerCase(Locale.ROOT).contains(query)).toList();
        int count = Math.max(3, (right - left) / TILE_W), w = (right - left) / count;
        int rows = (shown.size() + count - 1) / count;
        maxScroll = Math.max(0, rows * TILE_H - (bottom - top));
        scroll = Math.min(scroll, maxScroll);
        if (shown.isEmpty()) center(c, "Nic nie znaleziono", px + pw / 2, top + 20, Ui.MUTED);
        c.enableScissor(left, top, right, bottom);
        boolean mouseIn = my >= top && my < bottom;
        for (int i = 0; i < shown.size(); i++) {
            int x = left + i % count * w, y = top + i / count * TILE_H - scroll;
            if (y + TILE_H < top || y > bottom) continue;
            Module m = shown.get(i);
            boolean over = mouseIn && Ui.inside(mx, my, x, y, w, TILE_H);
            boolean on = m.on() != null && m.on().getAsBoolean();
            boolean options = !m.options().isEmpty();
            boolean gear = over && options && Ui.inside(mx, my, x + w - 14, y + 2, 12, 12);
            Ui.round(c, x + 1, y + 1, w - 2, TILE_H - 2, 6, on ? 0xFF2F9D5C : over ? 0xFF3C5A47 : 0xFF243529);
            Ui.round(c, x + 2, y + 2, w - 4, TILE_H - 4, 5, over ? 0xFF213729 : 0xFF17261D);
            smallCentre(c, m.name(), x + w / 2, y + 34, 0xFFFFFFFF, w - 7);
            String label = m.on() == null ? m.button() : on ? "WŁĄCZONE" : "WYŁĄCZONE";
            Ui.round(c, x + 4, y + TILE_H - 15, w - 8, 11, 4, m.on() == null ? 0xFF2D5A44 : on ? GREEN : 0xFF6E2A3B);
            smallCentre(c, label, x + w / 2, y + TILE_H - 12, 0xFFFFFFFF, w - 10);
            if (options) {
                Ui.round(c, x + w - 14, y + 3, 11, 11, 3, gear ? Ui.ACCENT : 0xFF2A4234);
                Ui.icon(c, Ui.SLIDERS, x + w - 13, y + 4, 1, gear ? 0xFF07140C : Ui.TEXT);
            }
            picture(c, m.icon(), x + w / 2 - 11, y + 8, 22, on || m.on() == null);
            if (over) {
                hover = m;
                if (gear) hits.add(new Hit(x + w - 14, y + 2, 12, 12, () -> open = m));
                hits.add(new Hit(x, y, w, TILE_H, m.click()));
            }
        }
        c.disableScissor();
        if (maxScroll > 0) {
            int view = bottom - top, bar = Math.max(20, view * view / (view + maxScroll)), at = top + (view - bar) * scroll / maxScroll;
            Ui.round(c, right + 2, at, 3, bar, 1, Ui.ACCENT);
        }
    }

    /** The chosen tile's switch and settings, in the same window. */
    private void options(DrawContext c, int mx, int my) {
        Module m = open;
        int x = px + pw / 2 - 100, y = py + HEADER + 2, bottom = py + ph - 6;
        press(c, mx, my, px + 8, y, 46, 14, "< Wróć", 0xFF1C2E23, 0xFF2A4234, () -> { open = null; binding = null; });
        picture(c, m.icon(), px + pw / 2 - 15, y, 30, true);
        center(c, m.name(), px + pw / 2, y + 34, Ui.TEXT);
        smallCentre(c, m.about(), px + pw / 2, y + 45, Ui.MUTED, 240);
        y += 55;
        if (m.on() != null) {
            boolean on = m.on().getAsBoolean();
            press(c, mx, my, x, y, 200, 15, on ? "WŁĄCZONE" : "WYŁĄCZONE", on ? GREEN : RED, on ? GREEN_HOVER : RED_HOVER, m.click());
        } else {
            press(c, mx, my, x, y, 200, 15, m.button(), 0xFF40905B, Ui.ACCENT, m.click());
        }
        y += 17;
        int step = Math.min(17, (bottom - y) / Math.max(1, m.options().size()));
        for (Row row : m.options()) {
            press(c, mx, my, x, y, 200, step - 2, row.label().get(), 0xFF1C2E23, 0xFF2A4234, row.click());
            y += step;
        }
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (binding != null) { // mouse side buttons can be bound too; left and right click cancel
            if (button >= 2) bind(InputUtil.Type.MOUSE.createFromCode(button)); else binding = null;
            return true;
        }
        if (button == 1 && hover != null && !hover.options().isEmpty()) { open = hover; BikiClientFeatures.click(client); return true; }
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
        if (binding != null) {
            if (key == 256) binding = null; else bind(InputUtil.fromKeyCode(key, scan));
            return true;
        }
        if (key == 256 && open != null) { open = null; return true; }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (vertical * 24)));
        return true;
    }
    @Override public boolean shouldPause() { return false; }
}
