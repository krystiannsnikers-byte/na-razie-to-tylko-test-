package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Death animation: your character stands there and a car falls on its head. Then the normal death screen stays. */
public final class BikiCarDrop {
    private static final Identifier CAR = Identifier.of("biki_mod", "textures/gui/car.png");
    private static final long FALL_FROM = 450, LANDING = 950, END = 3200;
    private static long start;
    private static float previous = 20f;
    private static boolean landed;

    private BikiCarDrop() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof DeathScreen) {
                ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) -> render(context));
            }
        });
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null) { previous = 20f; start = 0; return; }
        float health = mc.player.getHealth();
        if (BikiModClient.config.carDrop && health <= 0f && previous > 0f) startDeath();
        if (health > 0f && previous <= 0f) start = 0; // respawned
        if (start > 0 && !landed && System.currentTimeMillis() - start >= LANDING) {
            landed = true;
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, 1f));
        }
        previous = health;
    }

    static void startDeath() { start = System.currentTimeMillis(); landed = false; }

    private static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (start == 0 || mc.player == null) return;
        long t = System.currentTimeMillis() - start;
        if (t > END) { start = 0; return; }
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        int figure = (int) (h * 0.42f), cx = w / 2, feet = (int) (h * 0.84f);
        float size = figure * 1.15f / 160f;                       // the car is a bit wider than the player is tall
        float fall = Math.max(0f, Math.min(1f, (t - FALL_FROM) / (float) (LANDING - FALL_FROM)));
        float hit = t < LANDING ? 0f : Math.min(1f, (t - LANDING) / 130f);
        float squash = 1f - 0.5f * hit;
        float shake = t >= LANDING && t < LANDING + 350 ? (float) Math.sin(t * 0.09) * 5f * (1f - (t - LANDING) / 350f) : 0f;
        float leave = t > END - 400 ? (t - END + 400) / 400f : 0f;  // everything sinks out of sight at the end

        c.getMatrices().push();
        c.getMatrices().translate(shake, leave * leave * h, 100f);
        // Ground and shadow.
        int shadow = (int) (figure * (0.25f + 0.35f * fall));
        Ui.round(c, cx - shadow, feet - 4, shadow * 2, 9, 4, 0x90000000);

        // Your character, flattened when the car lands.
        c.getMatrices().push();
        c.getMatrices().translate(cx, feet, 0f);
        c.getMatrices().scale(1f + 0.25f * hit, squash, 1f);
        c.getMatrices().translate(-cx, -feet, 0f);
        figure(c, mc, cx, feet, figure);
        c.getMatrices().pop();

        // The car: waits above the screen, falls faster and faster, bounces on the head.
        float top = feet - figure * squash;
        float rest = top - 29f * size;
        float y = t < LANDING ? -60f * size + (rest + 60f * size) * fall * fall : rest;
        float bounce = t >= LANDING && t < LANDING + 300 ? (float) Math.sin((t - LANDING) / 300.0 * Math.PI) * 14f * size : 0f;
        c.getMatrices().push();
        c.getMatrices().translate(cx, y - bounce, 400f);
        c.getMatrices().scale(size, size, 1f);
        float tilt = t < LANDING ? 26f * (1f - fall) : 5f * hit;
        c.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tilt));
        c.drawTexture(CAR, -80, -40, 0f, 0f, 160, 80, 160, 80);
        c.getMatrices().pop();

        // Dust flying out of both sides.
        long dust = t - LANDING;
        if (dust >= 0 && dust < 600) {
            float p = dust / 600f;
            c.getMatrices().push();
            c.getMatrices().translate(0f, 0f, 450f);
            for (int i = 0; i < 14; i++) {
                int side = i % 2 == 0 ? -1 : 1, r = 3 + i % 4 * 2;
                int dx = (int) (cx + side * (figure * 0.3f + i * 4 + p * figure * 0.7f)), dy = (int) (feet - 4 - p * (8 + i * 3));
                Ui.round(c, dx - r, dy - r, r * 2, r * 2, r, Ui.alpha(0xFFD9D0C4, 1f - p));
            }
            c.getMatrices().pop();
        }
        if (t >= LANDING) {
            label(c, mc, "BUM!", cx - (int) (80 * size) - 22, (int) rest, 2f, 0xFFFF7A5C);
            label(c, mc, "ZGINĄŁEŚ", cx, Math.min(h - 14, feet + 12), 2f, 0xFFFFD84D);
        }
        c.getMatrices().pop();
    }

    private static void figure(DrawContext c, MinecraftClient mc, int cx, int feet, int height) {
        // A dead player is drawn lying down, so it stands up again just for this picture.
        int death = mc.player.deathTime, hurt = mc.player.hurtTime;
        mc.player.deathTime = 0;
        mc.player.hurtTime = 0;
        try {
            int size = (int) (height / 1.9f);
            InventoryScreen.drawEntity(c, cx - height / 2, feet - height, cx + height / 2, feet, size, 0.0625f, cx, feet - height / 2f, mc.player);
        } finally {
            mc.player.deathTime = death;
            mc.player.hurtTime = hurt;
        }
    }

    private static void label(DrawContext c, MinecraftClient mc, String text, int cx, int y, float scale, int color) {
        c.getMatrices().push();
        c.getMatrices().translate(cx, y, 500f);
        c.getMatrices().scale(scale, scale, 1f);
        c.drawTextWithShadow(mc.textRenderer, Text.literal(text), -mc.textRenderer.getWidth(text) / 2, -4, color);
        c.getMatrices().pop();
    }
}
