package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;

/** Own crosshair: shape, colour and size are picked in the menu. */
public final class BikiCrosshair {
    private static final String[] SHAPES = {"plus", "kropka", "kółko", "krzyż X", "kwadrat", "diament", "celownik T", "strzałka", "snajper"};
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF4CFF88, 0xFFFF4F64, 0xFF35D6E8, 0xFFFFE04F, 0xFFFF6FC4};
    private static final String[] COLOR_NAMES = {"biały", "zielony", "czerwony", "turkusowy", "żółty", "różowy"};
    private BikiCrosshair() {}

    public static String shapeName() { return SHAPES[Math.floorMod(BikiModClient.config.crossShape, SHAPES.length)]; }
    public static String colorName() { return COLOR_NAMES[Math.floorMod(BikiModClient.config.crossColor, COLOR_NAMES.length)]; }
    public static void nextShape() { BikiModClient.config.crossShape = (BikiModClient.config.crossShape + 1) % SHAPES.length; BikiModClient.config.save(); }
    public static void nextColor() { BikiModClient.config.crossColor = (BikiModClient.config.crossColor + 1) % COLORS.length; BikiModClient.config.save(); }
    public static void nextSize() { BikiModClient.config.crossSize = BikiModClient.config.crossSize % 3 + 1; BikiModClient.config.save(); }

    /** cx, cy is the middle of the crosshair. */
    public static void draw(DrawContext c, int cx, int cy) {
        BikiConfig cfg = BikiModClient.config;
        int color = COLORS[Math.floorMod(cfg.crossColor, COLORS.length)], s = Math.max(1, Math.min(3, cfg.crossSize)), r = 2 + s * 2;
        switch (Math.floorMod(cfg.crossShape, SHAPES.length)) {
            case 1 -> c.fill(cx - s + 1, cy - s + 1, cx + s, cy + s, color);
            case 2 -> {
                for (int a = 0; a < 48; a++) {
                    int x = cx + (int) Math.round(Math.cos(a * Math.PI / 24) * r), y = cy + (int) Math.round(Math.sin(a * Math.PI / 24) * r);
                    c.fill(x, y, x + 1, y + 1, color);
                }
                c.fill(cx, cy, cx + 1, cy + 1, color);
            }
            case 3 -> {
                for (int i = 2; i <= r; i++) {
                    c.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, color);
                    c.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, color);
                    c.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, color);
                    c.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, color);
                }
            }
            case 4 -> {
                c.fill(cx - r, cy - r, cx + r + 1, cy - r + 1, color);
                c.fill(cx - r, cy + r, cx + r + 1, cy + r + 1, color);
                c.fill(cx - r, cy - r, cx - r + 1, cy + r + 1, color);
                c.fill(cx + r, cy - r, cx + r + 1, cy + r + 1, color);
            }
            case 5 -> {
                for (int i = 0; i <= r; i++) {
                    c.fill(cx - r + i, cy - i, cx - r + i + 1, cy - i + 1, color);
                    c.fill(cx + r - i, cy - i, cx + r - i + 1, cy - i + 1, color);
                    c.fill(cx - r + i, cy + i, cx - r + i + 1, cy + i + 1, color);
                    c.fill(cx + r - i, cy + i, cx + r - i + 1, cy + i + 1, color);
                }
            }
            case 6 -> {
                c.fill(cx - r, cy, cx - 1, cy + 1, color);
                c.fill(cx + 2, cy, cx + r + 1, cy + 1, color);
                c.fill(cx, cy + 2, cx + 1, cy + r + 1, color);
            }
            case 7 -> {
                for (int i = 0; i <= r; i++) {
                    c.fill(cx - i, cy + i, cx - i + 1, cy + i + 2, color);
                    c.fill(cx + i, cy + i, cx + i + 1, cy + i + 2, color);
                }
            }
            case 8 -> {
                c.fill(cx - r * 2, cy, cx - 2, cy + 1, color);
                c.fill(cx + 3, cy, cx + r * 2 + 1, cy + 1, color);
                c.fill(cx, cy - r * 2, cx + 1, cy - 2, color);
                c.fill(cx, cy + 3, cx + 1, cy + r * 2 + 1, color);
                c.fill(cx, cy, cx + 1, cy + 1, 0xFFFF3B3B);
            }
            default -> {
                c.fill(cx - r, cy, cx - 1, cy + 1, color);
                c.fill(cx + 2, cy, cx + r + 1, cy + 1, color);
                c.fill(cx, cy - r, cx + 1, cy - 1, color);
                c.fill(cx, cy + 2, cx + 1, cy + r + 1, color);
            }
        }
    }
}
