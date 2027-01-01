package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Mod menu laid out like an inventory: tabs on the left, a grid of item slots, the chosen feature on the right. */
public final class BikiHubScreen extends Screen {
    private record Row(Supplier<String> label, BooleanSupplier on, Runnable click) {}
    /** on == null means the tile has no switch: its bottom button runs the action. */
    private record Module(String tab, String name, BooleanSupplier on, Runnable click, String button, List<Row> options, ItemStack item, String about) {}
    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private static final String[] TABS = {"Wszystko", "HUD", "PvP", "Gra", "Wygląd", "Dźwięki", "Inne"};
    private static final int CARD_W = 58, CARD_H = 40, HEADER = 32, TABS_W = 68, SIDE_W = 138;
    /** Smoke test: how long the window takes to draw. */
    static long spent;
    static int frames;
    private static final Item[] TAB_ICONS = {Items.CHEST, Items.COMPASS, Items.DIAMOND_SWORD, Items.GRASS_BLOCK, Items.LEATHER_CHESTPLATE, Items.NOTE_BLOCK, Items.REDSTONE};
    private static final int GREEN = 0xFF2E9E5B, GREEN_HOVER = 0xFF37B96C, RED = 0xFF8E2F45, RED_HOVER = 0xFFAA3953;
    private static int tab;
    private final List<Module> modules = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private Module open;
    private Module hover;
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
    private void module(String tabName, String name, Item item, String about, BooleanSupplier get, Consumer<Boolean> set, Row... options) {
        modules.add(new Module(tabName, name, get, () -> flip(get, set), null, List.of(options), new ItemStack(item), about));
    }
    private void button(String tabName, String name, Item item, String about, String label, Runnable run, Row... options) {
        modules.add(new Module(tabName, name, null, run, label, List.of(options), new ItemStack(item), about));
    }
    private void picture(DrawContext c, Module m, int x, int y, float scale) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(scale, scale, 1);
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
        pw = Math.min(width - 12, 468);
        ph = Math.min(height - 12, 264);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        String old = search == null ? "" : search.getText();
        search = new TextFieldWidget(textRenderer, px + pw - 118, py + 12, 78, 12, Text.literal("Szukaj"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Szukaj..."));
        search.setText(old);
        search.setChangedListener(v -> scroll = 0);
        addDrawableChild(search);

        BikiClientFeatures.volumePercent(BikiClientFeatures.HIT); // makes sure saved settings are loaded
        BikiConfig cfg = BikiModClient.config;
        Row move = action(() -> "Przesuń na ekranie", () -> client.setScreen(new BikiHudEditorScreen()));
        modules.clear();
        // ---- PvP
        module("PvP", "Licznik CPS", Items.STONE_BUTTON, "Kliknięcia na sekundę", () -> BikiModClient.cpsEnabled, v -> {
            BikiModClient.setCpsEnabled(v);
            for (BikiHuds.Chip chip : BikiHuds.all()) if (chip.id.startsWith("cps")) BikiHuds.set(chip, v);
        });
        module("PvP", "Keystrokes", Items.TRIPWIRE_HOOK, "WSAD, spacja i mysz", () -> BikiModClient.keystrokesEnabled, BikiModClient::setKeystrokesEnabled, move);
        module("PvP", "Auto sprint", Items.FEATHER, "Stały sprint", () -> cfg.autoSprint, v -> cfg.autoSprint = v);
        module("PvP", "Przełącz skradanie", Items.LEATHER_BOOTS, "Skradanie bez trzymania", () -> client.options.getSneakToggled().getValue(),
                v -> { client.options.getSneakToggled().setValue(v); client.options.write(); });
        module("PvP", "Stan zbroi", Items.DIAMOND_CHESTPLATE, "Zbroja, miecz i ich zużycie", () -> cfg.armorShown, v -> cfg.armorShown = v,
                action(() -> "Plecak: " + (cfg.eqBackpack ? "pokazany" : "ukryty"), () -> { cfg.eqBackpack = !cfg.eqBackpack; cfg.save(); }), move);
        module("PvP", "Efekty mikstur", Items.POTION, "Ikony efektów i czas", () -> cfg.effectsShown, v -> cfg.effectsShown = v, move);
        module("PvP", "Hitboxy", Items.ARMOR_STAND, "Ramki wokół postaci", () -> BikiClientFeatures.hitboxes, v -> BikiClientFeatures.hitboxes = v);
        button("PvP", "Kolor trafienia", Items.RED_DYE, "Błysk trafionego gracza", "ZMIEŃ", BikiExtras::nextHitColor,
                action(() -> "Kolor: " + BikiExtras.hitColorName(), BikiExtras::nextHitColor));
        module("PvP", "Celownik", Items.TARGET, "Własny celownik", () -> BikiModClient.customCrosshairEnabled, BikiModClient::setCustomCrosshairEnabled,
                action(() -> "Kształt: " + BikiCrosshair.shapeName(), BikiCrosshair::nextShape),
                action(() -> "Kolor: " + BikiCrosshair.colorName(), BikiCrosshair::nextColor),
                action(() -> "Rozmiar: " + cfg.crossSize, BikiCrosshair::nextSize), move);
        module("PvP", "Kamera 360", Items.ENDER_EYE, "Trzymaj lewy ALT", () -> cfg.freeLook, v -> cfg.freeLook = v);
        module("PvP", "Combo", Items.BLAZE_POWDER, "Długość serii uderzeń", () -> cfg.comboShown, v -> cfg.comboShown = v);
        module("PvP", "TNT timer", Items.TNT, "Czas do wybuchu", () -> cfg.tntTimer, v -> cfg.tntTimer = v);
        module("PvP", "Obramówka bloku", Items.RED_BED, "Ramka celowanego bloku", () -> cfg.blockOverlay, v -> cfg.blockOverlay = v);
        for (BikiHuds.Chip chip : BikiHuds.all()) {
            if (chip.id.startsWith("cps")) continue;
            modules.add(new Module(chip.group, chip.name, chip::on, () -> BikiHuds.set(chip, !chip.on()), null, List.of(move), chip.icon, "Licznik na ekranie"));
        }
        // ---- normal game and FPS
        module("Gra", "Licznik FPS", Items.CLOCK, "Klatki na sekundę", () -> cfg.fpsShown, v -> cfg.fpsShown = v, move);
        module("Gra", "Ping", Items.LIGHTNING_ROD, "Opóźnienie serwera", () -> cfg.pingShown, v -> cfg.pingShown = v, move);
        module("Gra", "Kordy i kierunek", Items.MAP, "XYZ oraz N S E W", () -> cfg.coordsShown, v -> cfg.coordsShown = v, move);
        module("Gra", "Waypointy", Items.LODESTONE, "B zapisuje punkt", () -> cfg.waypoints, v -> cfg.waypoints = v,
                action(() -> "Zapisz tutaj (" + BikiExtras.points().size() + ")", BikiExtras::addPoint),
                action(() -> "Usuń najbliższy", BikiExtras::removeNearest),
                action(() -> "Usuń wszystkie", BikiExtras::removeAll));
        module("Gra", "Jasność", Items.GLOWSTONE, "Widać w jaskiniach", () -> cfg.fullbright, v -> cfg.fullbright = v);
        button("Gra", "Pora dnia", Items.SUNFLOWER, "Tylko u Ciebie", "ZMIEŃ", BikiExtras::nextTime,
                action(() -> "Pora: " + BikiExtras.timeName(), BikiExtras::nextTime));
        module("Gra", "Zegar", Items.PAPER, "Prawdziwa godzina", () -> cfg.clockShown, v -> cfg.clockShown = v);
        module("Gra", "Zoom (C)", Items.SPYGLASS, "Przybliżenie", () -> cfg.zoomEnabled, v -> cfg.zoomEnabled = v,
                action(() -> "Przybliżenie: x" + cfg.zoomLevel, () -> { cfg.zoomLevel = cfg.zoomLevel >= 8 ? 2 : cfg.zoomLevel + 1; cfg.save(); }));
        module("Gra", "Prędkość", Items.SUGAR, "Metry na sekundę", () -> cfg.speedShown, v -> cfg.speedShown = v);
        module("Gra", "Biom", Items.OAK_SAPLING, "Gdzie jesteś", () -> cfg.biomeShown, v -> cfg.biomeShown = v);
        module("Inne", "FPS Boost", Items.FIREWORK_ROCKET, "Więcej klatek", () -> BikiModClient.performanceEnabled, BikiModClient::setPerformanceEnabled,
                action(() -> "Profil: MAX FPS", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.MAX)),
                action(() -> "Profil: dużo FPS", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.LOW)),
                action(() -> "Profil: ładnie", () -> BikiModClient.applyPerformancePreset(BikiPerformance.Preset.QUALITY)));
        module("Inne", "Słaby PC", Items.OAK_PLANKS, "4 chunki, bez ozdób", () -> cfg.potato(), v -> BikiModClient.applyPerformancePreset(v ? BikiPerformance.Preset.POTATO : BikiPerformance.Preset.LOW));
        module("Inne", "Bez cząsteczek", Items.GUNPOWDER, "Mniej efektów", () -> cfg.noParticles, v -> cfg.noParticles = v);
        module("Inne", "Ukryj dalekie", Items.FERMENTED_SPIDER_EYE, "Dalekie przedmioty znikają", () -> cfg.hideFarItems, v -> cfg.hideFarItems = v);
        module("Inne", "Bez deszczu", Items.WATER_BUCKET, "Czyste niebo", () -> cfg.noRain, v -> cfg.noRain = v);
        // ---- looks
        module("Wygląd", "Logo w rogu", Items.EMERALD, "Także przy skrzynce", () -> cfg.cornerLogo, v -> cfg.cornerLogo = v);
        module("Wygląd", "Leżące przedmioty", Items.APPLE, "Item physics", () -> cfg.itemPhysics, v -> cfg.itemPhysics = v);
        module("Wygląd", "Niski ogień", Items.CAMPFIRE, "Płomienie nie zasłaniają", () -> cfg.lowFire, v -> cfg.lowFire = v);
        button("Wygląd", "Tablica wyników", Items.OAK_SIGN, "Ramka po prawej", "ZMIEŃ", () -> { cfg.scoreboard = (cfg.scoreboard + 1) % 3; cfg.save(); },
                action(() -> "Teraz: " + new String[]{"zwykła", "mała", "ukryta"}[Math.floorMod(cfg.scoreboard, 3)], () -> { cfg.scoreboard = (cfg.scoreboard + 1) % 3; cfg.save(); }));
        module("Wygląd", "Ukryj bossbar", Items.WITHER_SKELETON_SKULL, "Pasek bossa na górze", () -> cfg.hideBossbar, v -> cfg.hideBossbar = v);
        module("Wygląd", "Łączenie czatu", Items.WRITABLE_BOOK, "Powtórki jako (x3)", () -> cfg.chatStack, v -> cfg.chatStack = v);
        module("Wygląd", "Czat bez tła", Items.GLASS_PANE, "Czystszy czat", () -> client.options.getTextBackgroundOpacity().getValue() < 0.01,
                v -> { client.options.getTextBackgroundOpacity().setValue(v ? 0.0 : 0.5); client.options.write(); });
        button("Wygląd", "Nick nad głową", Items.NAME_TAG, "Serca przy nickach", "ZMIEŃ", () -> { cfg.nickHearts = !cfg.nickHearts; cfg.save(); },
                action(() -> "Serca innych: " + (cfg.nickHearts ? "tak" : "nie"), () -> { cfg.nickHearts = !cfg.nickHearts; cfg.save(); }),
                action(() -> "Mój nick: " + (cfg.ownNick ? "tak" : "nie"), () -> { cfg.ownNick = !cfg.ownNick; cfg.save(); }));
        module("Wygląd", "Tęczowy HUD", Items.PRISMARINE_CRYSTALS, "Kolor płynnie się zmienia", () -> cfg.rainbow, v -> { cfg.rainbow = v; if (!v) BikiTheme.apply(); });
        button("Wygląd", "Ślad za tobą", Items.BLAZE_POWDER, "Cząsteczki przy biegu", "ZMIEŃ", BikiExtras::nextTrail,
                action(() -> "Ślad: " + BikiExtras.trailName(), BikiExtras::nextTrail));
        button("Wygląd", "Kolor ramki", Items.LIME_STAINED_GLASS, "Ramka bloku i łóżka", "ZMIEŃ", BikiOutline::nextColor,
                action(() -> "Ramka: " + BikiOutline.colorName(), BikiOutline::nextColor));
        module("PvP", "Puls życia", Items.NETHER_STAR, "Nasz: przy 3 sercach", () -> cfg.lowHpPulse, v -> cfg.lowHpPulse = v);
        module("PvP", "Alarm zbroi", Items.BELL, "Nasz: zbroja pęka", () -> cfg.armorAlarm, v -> cfg.armorAlarm = v);
        module("Wygląd", "Cały HUD", Items.PAINTING, "Wszystko na ekranie", () -> BikiModClient.hudEnabled, BikiModClient::setHudEnabled, move);
        button("Wygląd", "Styl HUD", Items.BRUSH, "Kolory i rozmiar", "ZMIEŃ", BikiTheme::nextColor,
                action(() -> "Ramka: " + BikiTheme.styleName(), BikiTheme::nextStyle),
                action(() -> "Kolor: " + BikiTheme.colorName(), BikiTheme::nextColor),
                action(() -> "Tło: " + BikiTheme.background() + "%", BikiTheme::nextBackground),
                action(() -> "Rozmiar: " + BikiTheme.size() + "%", BikiTheme::nextSize), move);
        button("Wygląd", "Maska", Items.CARVED_PUMPKIN, "Szafa: maski", "ZMIEŃ", BikiMasks::next, action(() -> "Maska: " + BikiMasks.name(), BikiMasks::next));
        button("Wygląd", "Emotki", Items.MUSIC_DISC_CAT, "Szafa: tańce", "OTWÓRZ", () -> client.setScreen(new BikiEmotesScreen()));
        button("Wygląd", "Koło (V)", Items.COMPASS, "Koło emotek", "OTWÓRZ", () -> client.setScreen(new BikiWheelScreen()));
        // ---- sounds
        module("Dźwięki", "Bicie", Items.IRON_SWORD, "Własny dźwięk ciosu", () -> BikiClientFeatures.hitSounds, v -> BikiClientFeatures.hitSounds = v, sound(BikiClientFeatures.HIT));
        module("Dźwięki", "Stawianie", Items.BRICKS, "Dźwięk stawiania", () -> BikiClientFeatures.placeSounds, v -> BikiClientFeatures.placeSounds = v, sound(BikiClientFeatures.PLACE));
        module("Dźwięki", "Niszczenie", Items.IRON_PICKAXE, "Dźwięk niszczenia", () -> BikiClientFeatures.breakSounds, v -> BikiClientFeatures.breakSounds = v, sound(BikiClientFeatures.BREAK));
        module("Dźwięki", "Klawiatura", Items.LEVER, "Klik klawiszy", () -> BikiClientFeatures.keyboardSounds, v -> BikiClientFeatures.keyboardSounds = v, sound(BikiClientFeatures.KEY));
        module("Dźwięki", "Klik w menu", Items.OAK_BUTTON, "Klik w menu", () -> BikiClientFeatures.mouseSounds, v -> BikiClientFeatures.mouseSounds = v);
        button("Gra", "Szukaj piosenki", Items.MUSIC_DISC_PIGSTEP, "Szukaj w Spotify", "OTWÓRZ", () -> client.setScreen(new BikiSongScreen()));
        button("Dźwięki", "Spotify", Items.JUKEBOX, "Sterowanie muzyką", "PLAY / PAUZA", BikiClientFeatures::spotifyPlayPause,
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

    /** A sunken slot like in the inventory: dark top and left edge, light bottom and right one. */
    private static void slot(DrawContext c, int x, int y, int size, int inside) {
        c.fill(x, y, x + size, y + size, inside);
        c.fill(x, y, x + size, y + 1, 0xFF050A07);
        c.fill(x, y, x + 1, y + size, 0xFF050A07);
        c.fill(x, y + size - 1, x + size, y + size, 0xFF4E6A58);
        c.fill(x + size - 1, y, x + size, y + size, 0xFF4E6A58);
    }
    /** A raised window edge, the other way round. */
    private static void frame(DrawContext c, int x, int y, int w, int h) {
        c.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF050A07);
        c.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF4E6A58);
        c.fill(x, y, x + w + 1, y + h + 1, 0xFF111C15);
        c.fill(x, y, x + w, y + h, 0xFF1E3025);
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
        c.fill(0, -10, width, height, 0x70000000);
        frame(c, px, py, pw, ph);
        Ui.logo(c, px + 17, py + 16, 8, 1f);
        c.drawTextWithShadow(textRenderer, Text.literal("Ziple Client"), px + 31, py + 8, Ui.ACCENT);
        c.drawText(textRenderer, Text.literal(client.getCurrentFps() + " FPS"), px + 31, py + 19, Ui.MUTED, false);
        slot(c, px + pw - 30, py + 6, 22, Ui.inside(mx, my, px + pw - 30, py + 6, 22, 22) ? 0xFF8A2E4A : 0xFF14221A);
        Ui.icon(c, Ui.CLOSE, px + pw - 22, py + 14, 1, Ui.TEXT);
        hits.add(new Hit(px + pw - 30, py + 6, 22, 22, this::close));
        c.fill(px + pw - 134, py + 8, px + pw - 34, py + 26, 0xFF0B140E);
        Ui.icon(c, Ui.SEARCH, px + pw - 129, py + 14, 1, Ui.MUTED);

        for (int i = 0; i < TABS.length; i++) {
            int index = i, x = px + 6, y = py + HEADER + 2 + i * Math.min(30, (ph - HEADER - 6) / TABS.length), th = Math.min(28, (ph - HEADER - 6) / TABS.length - 2);
            boolean over = Ui.inside(mx, my, x, y, TABS_W - 4, th);
            Ui.round(c, x, y, TABS_W - 4, th, 5, i == tab ? 0xFF2E9E5B : over ? 0xFF35503F : 0xFF14221A);
            c.drawItem(new ItemStack(TAB_ICONS[i]), x + 3, y + (th - 16) / 2);
            small(c, TABS[i], x + 22, y + (th - 6) / 2, Ui.TEXT, TABS_W - 28);
            hits.add(new Hit(x, y, TABS_W - 4, th, () -> { tab = index; scroll = 0; search.setText(""); }));
        }

        renderGrid(c, mx, my);
        renderSide(c, mx, my);
        c.getMatrices().pop();
    }

    /** Text at three quarters of the size, cut to the given width. */
    private void small(DrawContext c, String text, int x, int y, int color, int max) {
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(0.75f, 0.75f, 1);
        c.drawText(textRenderer, Text.literal(textRenderer.trimToWidth(text, (int) (max / 0.75f))), 0, 0, color, false);
        c.getMatrices().pop();
    }

    private void renderGrid(DrawContext c, int mx, int my) {
        int left = px + TABS_W + 6, top = py + HEADER + 2, right = px + pw - SIDE_W - 6, bottom = py + ph - 16;
        String query = search.getText().toLowerCase(Locale.ROOT).trim();
        List<Module> shown = modules.stream().filter(m -> query.isEmpty()
                ? tab == 0 || m.tab().equals(TABS[tab])
                : m.name().toLowerCase(Locale.ROOT).contains(query) || m.tab().toLowerCase(Locale.ROOT).contains(query)).toList();
        int count = Math.max(2, (right - left) / CARD_W), w = (right - left) / count;
        int rows = (shown.size() + count - 1) / count;
        maxScroll = Math.max(0, rows * CARD_H - (bottom - top));
        scroll = Math.min(scroll, maxScroll);
        if (shown.isEmpty()) center(c, "Nic nie znaleziono", (left + right) / 2, top + 20, Ui.MUTED);
        c.enableScissor(left, top, right, bottom);
        boolean mouseIn = my >= top && my < bottom;
        for (int i = 0; i < shown.size(); i++) {
            int x = left + i % count * w, y = top + i / count * CARD_H - scroll;
            if (y + CARD_H < top || y > bottom) continue;
            Module m = shown.get(i);
            boolean over = mouseIn && Ui.inside(mx, my, x, y, w, CARD_H);
            boolean on = m.on() != null && m.on().getAsBoolean();
            boolean chosen = open != null && m.name().equals(open.name());
            Ui.round(c, x + 1, y + 1, w - 2, CARD_H - 2, 5, chosen ? 0xFFFFFFFF : on ? Ui.ACCENT : 0xFF31473A);
            Ui.round(c, x + 2, y + 2, w - 4, CARD_H - 4, 4, on ? (over ? 0xFF2C8A54 : 0xFF1F5F3B) : over ? 0xFF2A4234 : 0xFF14221A);
            picture(c, m, x + w / 2 - 8, y + 6, 1f);
            int tw = Math.min(w - 6, textRenderer.getWidth(m.name()) * 3 / 4);
            small(c, m.name(), x + (w - tw) / 2, y + 27, on || m.on() == null ? 0xFFFFFFFF : Ui.MUTED, w - 6);
            if (over) {
                hover = m;
                hits.add(new Hit(x, y, w, CARD_H, () -> { open = m; m.click().run(); }));
            }
        }
        c.disableScissor();
        c.drawText(textRenderer, Text.literal(textRenderer.trimToWidth("LPM: włącz   PPM: opcje", right - left)), left, py + ph - 11, Ui.MUTED, false);
        if (maxScroll > 0) {
            int view = bottom - top, bar = Math.max(20, view * view / (view + maxScroll));
            c.fill(right + 1, top + (view - bar) * scroll / maxScroll, right + 3, top + (view - bar) * scroll / maxScroll + bar, Ui.ACCENT);
        }
    }

    /** The right half: what is chosen, its switch and options. With nothing chosen: your character. */
    private void renderSide(DrawContext c, int mx, int my) {
        int x = px + pw - SIDE_W, y = py + HEADER + 2, w = SIDE_W - 6, bottom = py + ph - 6;
        c.fill(x, y, x + w, bottom, 0xFF0F1A13);
        if (open == null) {
            center(c, textRenderer.trimToWidth(client.getSession().getUsername(), w - 8), x + w / 2, y + 6, Ui.TEXT);
            if (client.player != null && TABS[tab].equals("Wygląd")) preview(c, x + 8, y + 18, w - 16, bottom - y - 34, mx, my);
            center(c, "Wybierz kafelek", x + w / 2, bottom - 11, Ui.MUTED);
            return;
        }
        slot(c, x + w / 2 - 18, y + 4, 36, 0xFF14221A);
        picture(c, open, x + w / 2 - 12, y + 10, 1.5f);
        center(c, textRenderer.trimToWidth(open.name(), w - 6), x + w / 2, y + 44, Ui.TEXT);
        center(c, textRenderer.trimToWidth(open.about(), w - 6), x + w / 2, y + 55, Ui.MUTED);
        y += 67;
        Module m = open;
        if (m.on() != null) {
            boolean on = m.on().getAsBoolean();
            press(c, mx, my, x + 4, y, w - 8, 15, on ? "WŁĄCZONE" : "WYŁĄCZONE", on ? GREEN : RED, on ? GREEN_HOVER : RED_HOVER, m.click());
        } else {
            press(c, mx, my, x + 4, y, w - 8, 15, m.button(), 0xFF40905B, Ui.ACCENT, m.click());
        }
        y += 17;
        int step = Math.min(17, (bottom - y) / Math.max(1, m.options().size()));
        for (Row row : m.options()) {
            press(c, mx, my, x + 4, y, w - 8, step - 2, row.label().get(), Ui.CARD, Ui.CARD_HOVER, row.click());
            y += step;
        }
    }

    private void preview(DrawContext c, int x, int y, int w, int h, int mx, int my) {
        InventoryScreen.drawEntity(c, x, y, x + w, y + h, (int) (h / 2.45f), 0.0625f, mx, my, client.player);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 1 && hover != null) { open = hover; BikiClientFeatures.click(client); return true; }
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
