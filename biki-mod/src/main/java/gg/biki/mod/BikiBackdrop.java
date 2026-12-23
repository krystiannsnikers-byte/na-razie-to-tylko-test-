package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;

/** Animated night-sky background used by the main menu and the loading screen. */
public final class BikiBackdrop {
    private BikiBackdrop() {}

    private static int mix(int a, int b, float f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int l = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return (r << 16) | (g << 8) | l;
    }

    public static void draw(DrawContext c, int w, int h, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255))) << 24;
        if (a == 0) return;
        for (int y = 0; y < h; y += 3) {
            float f = y / (float) h;
            int color = f < 0.6f ? mix(0x0A0816, 0x2A1650, f / 0.6f) : mix(0x2A1650, 0x6B2F75, (f - 0.6f) / 0.4f);
            c.fill(0, y, w, y + 3, a | color);
        }
        double time = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 90; i++) { // twinkling stars drifting sideways
            int sx = (int) ((i * 97.31 + time * (2 + i % 4)) % (w + 4)), sy = (i * 61) % Math.max(1, h * 2 / 3);
            int glow = (int) (alpha * (90 + 130 * Math.abs(Math.sin(time * 0.8 + i))));
            c.fill(sx, sy, sx + 1 + (i % 13 == 0 ? 1 : 0), sy + 1 + (i % 13 == 0 ? 1 : 0), (Math.min(255, glow) << 24) | 0xE9DBFF);
        }
        // Two rows of blocky hills sliding at different speeds.
        for (int layer = 0; layer < 2; layer++) {
            int block = layer == 0 ? 10 : 16;
            double shift = time * (layer == 0 ? 3 : 7);
            int offset = (int) (shift % block), first = (int) (shift / block);
            for (int x = -offset, i = first; x < w; x += block, i++) {
                double wave = Math.sin(i * (layer == 0 ? 0.21 : 0.33)) + 0.5 * Math.sin(i * 0.71 + layer * 2);
                int top = h - (int) (h * (layer == 0 ? 0.24 : 0.13) + wave * h * 0.05);
                top -= top % (block / 2);
                c.fill(x, top, x + block, h, a | (layer == 0 ? 0x1D1036 : 0x0F0A1E));
                c.fill(x, top, x + block, top + 2, a | (layer == 0 ? 0x5B3596 : 0x352159));
            }
        }
    }
}
