package gg.biki.mod;

import gg.biki.mod.ui.Ui;

/** Look chosen by the player: accent colour, HUD background and HUD size. */
public final class BikiTheme {
    private static final int[] COLORS = {0xFF9B6BFF, 0xFF4F9DFF, 0xFF2FD38A, 0xFFFF4F64, 0xFFFF6FC4, 0xFFFF9F43, 0xFF35D6E8, 0xFFB8BCC8};
    private static final String[] NAMES = {"fioletowy", "niebieski", "zielony", "czerwony", "różowy", "pomarańczowy", "turkusowy", "szary"};
    private static final int[] BACKGROUNDS = {0, 35, 75, 95};
    private static final int[] SIZES = {75, 90, 100, 115, 130};
    private BikiTheme() {}

    private static int wrap(int i, int n) { return Math.floorMod(i, n); }
    public static void apply() { Ui.ACCENT = COLORS[wrap(BikiModClient.config.theme, COLORS.length)]; }
    public static String colorName() { return NAMES[wrap(BikiModClient.config.theme, NAMES.length)]; }
    public static void nextColor() { BikiModClient.config.theme = wrap(BikiModClient.config.theme + 1, COLORS.length); apply(); BikiModClient.config.save(); }
    public static int background() { return BACKGROUNDS[wrap(BikiModClient.config.hudBackground, BACKGROUNDS.length)]; }
    public static void nextBackground() { BikiModClient.config.hudBackground = wrap(BikiModClient.config.hudBackground + 1, BACKGROUNDS.length); BikiModClient.config.save(); }
    /** Colour of HUD panels, with the chosen see-through amount. */
    public static int panel() { return (background() * 255 / 100 << 24) | 0x110E1C; }
    public static int size() { return SIZES[wrap(BikiModClient.config.hudSize, SIZES.length)]; }
    public static float scale() { return size() / 100f; }
    public static void nextSize() { BikiModClient.config.hudSize = wrap(BikiModClient.config.hudSize + 1, SIZES.length); BikiModClient.config.save(); }
    /** The accent with its own see-through amount. */
    public static int accent(int alpha) { return (alpha << 24) | (Ui.ACCENT & 0xFFFFFF); }
    public static int light() {
        int c = Ui.ACCENT, r = (c >> 16 & 255), g = (c >> 8 & 255), b = c & 255;
        return 0xFF000000 | (r + (255 - r) / 2 << 16) | (g + (255 - g) / 2 << 8) | (b + (255 - b) / 2);
    }
}
