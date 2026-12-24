package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** A car falls on your head: a small one when you drop to 3 hearts, a big one when you die. */
public final class BikiCarDrop {
    private static final Identifier CAR = Identifier.of("biki_mod", "textures/gui/car.png");
    private static final float LOW = 6f;
    private static long lowStart, deathStart, lastLow;
    private static float previous = 20f;
    private static boolean lowLanded, deathLanded;

    private BikiCarDrop() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof DeathScreen) {
                ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) -> renderDeath(context));
            }
        });
    }

    static void tick(MinecraftClient mc) {
        BikiConfig config = BikiModClient.config;
        if (mc.player == null) { previous = 20f; deathStart = lowStart = 0; return; }
        float health = mc.player.getHealth();
        long now = System.currentTimeMillis();
        if (config.carDrop) {
            if (config.carDeath && health <= 0f && previous > 0f) startDeath();
            else if (config.carLow && health > 0f && health <= LOW && previous > LOW && now - lastLow > 8000) startLow();
        }
        if (health > 0f && previous <= 0f) deathStart = 0; // respawned
        if (lowStart > 0 && !lowLanded && now - lowStart >= 380) { lowLanded = true; crash(mc, 0.5f); }
        if (deathStart > 0 && !deathLanded && now - deathStart >= 520) { deathLanded = true; crash(mc, 1f); }
        previous = health;
    }

    static void startLow() { lastLow = lowStart = System.currentTimeMillis(); lowLanded = false; }
    static void startDeath() { deathStart = System.currentTimeMillis(); deathLanded = false; lowStart = 0; }

    private static void crash(MinecraftClient mc, float volume) {
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, volume));
    }

    /** Low health warning: the car stays in the top part of the screen, the crosshair stays clear. */
    static void renderHud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (lowStart == 0 || mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof DeathScreen) return;
        long t = System.currentTimeMillis() - lowStart;
        if (t > 1900) { lowStart = 0; return; }
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        float size = Math.min(w * 0.3f, h * 0.45f) / 160f;
        float rest = h * 0.02f + 40f * size;
        float fade = t > 1400 ? (t - 1400) / 500f : 0f;
        draw(c, w / 2f, fall(t, 380, rest, size) - fade * fade * h * 0.6f, size, t, 380);
        if (t >= 380) center(c, mc, "ZOSTAŁY 3 SERCA!", w / 2, (int) (rest + 44f * size), 0xFFFF5C72);
    }

    private static void renderDeath(DrawContext c) {
        if (deathStart == 0) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long t = System.currentTimeMillis() - deathStart;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        float size = Math.min(w * 0.5f, h * 0.75f) / 160f;
        float rest = h / 4f + 56f - 40f * size;
        draw(c, w / 2f, fall(t, 520, rest, size), size, t, 520);
        if (t >= 520) center(c, mc, "AUTO NA ŁEB! ZGINĄŁEŚ", w / 2, (int) Math.max(6, rest - 44f * size - 6), 0xFFFFD84D);
    }

    /** Height of the car's middle: speeds up while falling, then bounces once. */
    private static float fall(long t, long landing, float rest, float size) {
        float from = -60f * size;
        if (t < landing) { float f = t / (float) landing; return from + (rest - from) * f * f; }
        float b = Math.min(1f, (t - landing) / 260f);
        return rest - (float) Math.sin(b * Math.PI) * 9f * size;
    }

    private static void draw(DrawContext c, float x, float y, float size, long t, long landing) {
        float tilt = t < landing ? 24f * (1f - t / (float) landing) : 0f;
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 200f);
        c.getMatrices().scale(size, size, 1f);
        c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tilt));
        c.drawTexture(CAR, -80, -40, 0f, 0f, 160, 80, 160, 80);
        long dust = t - landing;
        if (dust >= 0 && dust < 500) {
            float p = dust / 500f;
            for (int i = 0; i < 10; i++) {
                int side = i % 2 == 0 ? -1 : 1, r = 3 + i % 4 * 2;
                int dx = (int) (side * (55 + i * 4 + p * 46)), dy = (int) (34 - p * (6 + i * 2));
                Ui.round(c, dx - r, dy - r, r * 2, r * 2, r, Ui.alpha(0xFFD9D0C4, 1f - p));
            }
        }
        c.getMatrices().pop();
    }

    private static void center(DrawContext c, MinecraftClient mc, String text, int cx, int y, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(0f, 0f, 300f);
        c.drawTextWithShadow(mc.textRenderer, Text.literal(text), cx - mc.textRenderer.getWidth(text) / 2, y, color);
        c.getMatrices().pop();
    }
}
