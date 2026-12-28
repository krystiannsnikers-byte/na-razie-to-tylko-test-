package gg.biki.mod.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Small drawing kit: rounded boxes, switches, pixel icons and a pixel font that works before fonts load. */
public final class Ui {
    public static final int BG = 0xF2121316, CARD = 0xFF1B1D22, CARD_HOVER = 0xFF25282F, LINE = 0xFF30343D,
            ACCENT_2 = 0xFF58F18B, TEXT = 0xFFCFEBD8, MUTED = 0xFF7C8A81;
    public static int ACCENT = 0xFF2FD36F;
    private static final Identifier LOGO = Identifier.of("biki_mod", "textures/gui/logo.png"), LOGO_SMALL = Identifier.of("biki_mod", "textures/gui/logo_small.png");
    private Ui() {}

    public static int alpha(int color, float a) {
        int v = Math.max(0, Math.min(255, Math.round((color >>> 24) * a)));
        return (v << 24) | (color & 0xFFFFFF);
    }

    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void toggle(DrawContext c, int x, int y, boolean on) {
        round(c, x, y, 18, 10, 5, on ? ACCENT : 0xFF3A3D46);
        round(c, x + (on ? 9 : 1), y + 1, 8, 8, 4, 0xFFFFFFFF);
    }

    public static void icon(DrawContext c, String[] rows, int x, int y, int scale, int color) {
        for (int j = 0; j < rows.length; j++) {
            String row = rows[j];
            for (int i = 0; i < row.length(); i++) {
                if (row.charAt(i) != ' ') c.fill(x + i * scale, y + j * scale, x + (i + 1) * scale, y + (j + 1) * scale, color);
            }
        }
    }

    /** The Ziple Client mark, centred on (cx, cy). */
    public static void logo(DrawContext c, int cx, int cy, int radius, float a) {
        int size = radius * 2 + 4, source = size <= 40 ? 48 : 256;
        c.getMatrices().push();
        c.getMatrices().translate(cx - size / 2f, cy - size / 2f, 0f);
        c.getMatrices().scale(size / (float) source, size / (float) source, 1f);
        RenderSystem.enableBlend();
        c.setShaderColor(1f, 1f, 1f, a);
        c.drawTexture(source == 48 ? LOGO_SMALL : LOGO, 0, 0, 0f, 0f, source, source, source, source);
        c.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        c.getMatrices().pop();
    }

    /** Big pixel letters for the words BIKI CLIENT. */
    public static int word(DrawContext c, String text, int x, int y, int scale, int color) {
        for (char ch : text.toCharArray()) {
            String[] glyph = switch (ch) {
                case 'B' -> B; case 'I' -> I; case 'K' -> K; case 'C' -> C; case 'L' -> L; case 'E' -> E; case 'N' -> N; case 'T' -> T; case 'A' -> A; case 'U' -> U; case 'H' -> H; case 'R' -> R; case 'Z' -> Z; case 'P' -> P;
                default -> null;
            };
            if (glyph != null) icon(c, glyph, x, y, scale, color);
            x += (glyph == null ? 4 : glyph[0].length() + 2) * scale;
        }
        return x;
    }
    public static int wordWidth(String text, int scale) {
        int w = 0;
        for (char ch : text.toCharArray()) w += (ch == ' ' || ch == 'I' ? 4 : 9) * scale;
        return w - 2 * scale;
    }

    private static final String[] Z = {"#######", "     ##", "    ## ", "    ## ", "   ##  ", "  ##   ", "  ##   ", " ##    ", "#######"};
    private static final String[] P = {"###### ", "##   ##", "##   ##", "##   ##", "###### ", "##     ", "##     ", "##     ", "##     "};
    private static final String[] B = {"#####  ", "##  ## ", "##  ## ", "##  ## ", "#####  ", "##  ## ", "##  ## ", "##  ## ", "#####  "};
    private static final String[] I = {"##", "##", "##", "##", "##", "##", "##", "##", "##"};
    private static final String[] K = {"##  ## ", "##  ## ", "## ##  ", "####   ", "###    ", "####   ", "## ##  ", "##  ## ", "##  ## "};
    private static final String[] C = {" ##### ", "##   ##", "##     ", "##     ", "##     ", "##     ", "##     ", "##   ##", " ##### "};
    private static final String[] L = {"##     ", "##     ", "##     ", "##     ", "##     ", "##     ", "##     ", "##     ", "#######"};
    private static final String[] E = {"#######", "##     ", "##     ", "##     ", "###### ", "##     ", "##     ", "##     ", "#######"};
    private static final String[] N = {"##   ##", "###  ##", "###  ##", "#### ##", "## # ##", "## ####", "##  ###", "##  ###", "##   ##"};
    private static final String[] A = {"  ###  ", " ## ## ", "##   ##", "##   ##", "#######", "##   ##", "##   ##", "##   ##", "##   ##"};
    private static final String[] U = {"##   ##", "##   ##", "##   ##", "##   ##", "##   ##", "##   ##", "##   ##", "##   ##", " ##### "};
    private static final String[] H = {"##   ##", "##   ##", "##   ##", "##   ##", "#######", "##   ##", "##   ##", "##   ##", "##   ##"};
    private static final String[] R = {"###### ", "##   ##", "##   ##", "##   ##", "###### ", "####   ", "## ##  ", "##  ## ", "##   ##"};
    private static final String[] T = {"#######", "  ###  ", "  ###  ", "  ###  ", "  ###  ", "  ###  ", "  ###  ", "  ###  ", "  ###  "};

    public static final String[] SHOP = {"##        ", " #########", " #       #", "  #     # ", "  #######  ", "  #        ", "  #######  ", "           ", "   ##  ##  "};
    public static final String[] EMOTE = {"  #####  ", " #     # ", "#  # #  #", "#  # #  #", "#       #", "# #   # #", "#  ###  #", " #     # ", "  #####  "};
    public static final String[] GEAR = {"   ###   ", " # ### # ", " ####### ", "###   ###", "###   ###", "###   ###", " ####### ", " # ### # ", "   ###   "};
    public static final String[] GLOBE = {"  #####  ", " # # # # ", "#  # #  #", "#########", "#  # #  #", "#########", "#  # #  #", " # # # # ", "  #####  "};
    public static final String[] EXIT = {"#####    ", "#        ", "#     #  ", "#      # ", "#  ######", "#      # ", "#     #  ", "#        ", "#####    "};
    public static final String[] SLIDERS = {"         ", "  ##     ", "#########", "  ##     ", "         ", "     ##  ", "#########", "     ##  ", "         "};
    public static final String[] FPS = {"     ##  ", "    ##   ", "   ##    ", "  ###### ", "    ###  ", "    ##   ", "   ##    ", "  ##     ", "  #      "};
    public static final String[] PING = {"         ", "       ##", "       ##", "    ## ##", "    ## ##", " ## ## ##", " ## ## ##", " ## ## ##", "         "};
    public static final String[] PIN = {"   ###   ", "  #####  ", " ##   ## ", " ##   ## ", "  #####  ", "   ###   ", "    #    ", "         ", "  #####  "};
    public static final String[] ARMOR = {"###   ###", "#########", "## ### ##", "#  ###  #", "   ###   ", "  #####  ", "  #####  ", "  #####  ", "         "};
    public static final String[] POTION = {"   ###   ", "    #    ", "    #    ", "   # #   ", "  #   #  ", " ####### ", " ####### ", " ####### ", "  #####  "};
    public static final String[] KEYS = {"   ###   ", "   # #   ", "   ###   ", "         ", "### ### #", "# # # # #", "### ### #", "         ", "         "};
    public static final String[] CLICK = {"   ###   ", "  # # #  ", " #  #  # ", " ####### ", " #     # ", " #     # ", " #     # ", "  #   #  ", "   ###   "};
    public static final String[] CROSS = {"    #    ", "    #    ", "    #    ", "         ", "###   ###", "         ", "    #    ", "    #    ", "    #    "};
    public static final String[] SWORD = {"      ###", "     ####", "    #### ", " # ####  ", " #####   ", "  ###    ", " ## ##   ", "##   #   ", "#        "};
    public static final String[] BLOCK = {"    #    ", "  ## ##  ", "##     ##", "# ## ## #", "#   #   #", "#   #   #", "##  #  ##", "  ## ##  ", "    #    "};
    public static final String[] NOTE = {"    #####", "    #   #", "    #####", "    #   #", "    #   #", "  ###  ##", " #### ###", "  ##   # ", "         "};
    public static final String[] RUN = {"     ##  ", "     ##  ", "   ###   ", "  ## ### ", " #  ##   ", "    ###  ", "  ##  #  ", " ##   ## ", " #       "};
    public static final String[] ZOOM = {"  ###    ", " #   #   ", "#  #  #  ", "# ### #  ", "#  #  #  ", " #   #   ", "  ### ## ", "       ##", "        #"};
    public static final String[] TAG = {"         ", "#########", "#       #", "# ##  # #", "# # # # #", "# ##  # #", "#       #", "#########", "         "};
    public static final String[] HUD = {"#########", "#       #", "# ###   #", "#       #", "#    ## #", "#########", "    #    ", "  #####  ", "         "};
    public static final String[] TNT = {"      # #", "     #   ", "    #    ", "#########", "# # # # #", "#       #", "# # # # #", "#########", "         "};
    public static final String[] CLOSE = {"#     #", " #   # ", "  # #  ", "   #   ", "  # #  ", " #   # ", "#     #"};
    public static final String[] SEARCH = {" ###   ", "#   #  ", "#   #  ", "#   #  ", " ###   ", "    ## ", "     ##"};
}
