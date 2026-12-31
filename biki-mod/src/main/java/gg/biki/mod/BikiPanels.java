package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The two bigger panels: potion effects (only while you have any) and your equipment. */
public final class BikiPanels {
    /** Where each panel was drawn last (x, y, width, height), for the HUD editor and the small HUDs. */
    static final int[] effects = new int[4], eq = new int[4];
    /** Longest time seen for each effect, so the bar knows where it started. */
    private static final Map<String, Integer> longest = new HashMap<>();
    private static final String[] LEVELS = {"", " II", " III", " IV", " V"};
    private static final int ROW = 24;
    private BikiPanels() {}

    private record Line(String name, String time, float left, boolean ending, StatusEffectInstance effect) {}

    static void effects(DrawContext c, MinecraftClient mc, boolean editing) {
        List<Line> lines = new ArrayList<>();
        Map<String, Integer> seen = new HashMap<>();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            String key = e.getTranslationKey();
            int ticks = e.getDuration();
            int max = e.isInfinite() ? 1 : Math.max(longest.getOrDefault(key, 0), ticks);
            seen.put(key, max);
            int seconds = Math.max(0, ticks / 20), level = e.getAmplifier();
            String name = Text.translatable(key).getString() + (level >= 0 && level < LEVELS.length ? LEVELS[level] : " " + (level + 1));
            String time = e.isInfinite() ? "∞" : seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
            lines.add(new Line(name, time, e.isInfinite() ? 1f : ticks / (float) Math.max(1, max), !e.isInfinite() && seconds < 10, e));
        }
        longest.clear();
        longest.putAll(seen);
        if (lines.isEmpty() && !editing) { effects[2] = 0; return; }
        if (lines.isEmpty()) lines.add(new Line("Efekty mikstur", "0:30", 0.6f, false, null));

        float s = BikiTheme.scale();
        int screenW = mc.getWindow().getScaledWidth(), screenH = mc.getWindow().getScaledHeight();
        int w = 110;
        for (Line l : lines) w = Math.max(w, 34 + mc.textRenderer.getWidth(l.name()) + 8 + mc.textRenderer.getWidth(l.time()));
        int x = BikiHud.effX(), y = BikiHud.effY();
        if (x < 0) { x = BikiHud.infoX(); y = BikiHud.infoY() + Math.round(BikiWidgets.cardH * s) + 5; }
        int fits = Math.max(1, (int) ((screenH - y - 4) / (ROW * s)));
        if (lines.size() > fits) lines = lines.subList(0, fits);
        int h = lines.size() * ROW - 2;
        x = Math.max(0, Math.min(x, screenW - Math.round(w * s)));
        effects[0] = x; effects[1] = y; effects[2] = Math.round(w * s); effects[3] = Math.round(h * s);
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(s, s, 1);
        int top = 0;
        for (Line l : lines) {
            int color = l.ending() ? 0xFFFF5C72 : Ui.ACCENT;
            BikiTheme.panel(c, 0, top, w, ROW - 2);
            c.draw(); // the sprite is drawn at once, so the box behind it has to be on screen already
            if (l.effect() != null) c.drawSprite(3, top + 2, 0, 18, 18, mc.getStatusEffectSpriteManager().getSprite(l.effect().getEffectType()));
            else Ui.icon(c, Ui.POTION, 4, top + 4, 2, BikiTheme.light());
            c.drawTextWithShadow(mc.textRenderer, Text.literal(l.name()), 25, top + 4, Ui.TEXT);
            c.drawTextWithShadow(mc.textRenderer, Text.literal(l.time()), w - 6 - mc.textRenderer.getWidth(l.time()), top + 4, l.ending() ? color : BikiTheme.light());
            c.fill(25, top + 16, w - 6, top + 18, 0x40FFFFFF);
            c.fill(25, top + 16, 25 + Math.round((w - 31) * Math.min(1f, l.left())), top + 18, color);
            top += ROW;
        }
        c.getMatrices().pop();
    }

    static void eq(DrawContext c, MinecraftClient mc) {
        boolean bag = BikiModClient.config.eqBackpack;
        var inventory = mc.player.getInventory();
        int w = bag ? 170 : 122, h = bag ? 83 : 26;
        float s = BikiTheme.scale() * 0.8f;
        int screenW = mc.getWindow().getScaledWidth(), screenH = mc.getWindow().getScaledHeight();
        int sw = Math.round(w * s), sh = Math.round(h * s);
        int x = BikiHud.eqX(), y = BikiHud.eqY();
        if (x < 0) { x = screenW - sw - 4; y = screenH - sh - 4; }
        x = Math.max(0, Math.min(x, screenW - sw));
        y = Math.max(0, Math.min(y, screenH - sh));
        eq[0] = x; eq[1] = y; eq[2] = sw; eq[3] = sh;
        c.getMatrices().push();
        c.getMatrices().translate(x, y, 0);
        c.getMatrices().scale(s, s, 1);
        BikiTheme.panel(c, 0, 0, w, h);
        int left = (w - 114) / 2;
        for (int i = 0; i < 4; i++) slot(c, mc, inventory.getArmorStack(3 - i), left + i * 18, 4);
        slot(c, mc, mc.player.getMainHandStack(), left + 78, 4);
        slot(c, mc, mc.player.getOffHandStack(), left + 96, 4);
        if (bag) {
            c.fill(6, 24, w - 6, 25, BikiTheme.accent(120));
            for (int i = 0; i < 27; i++) slot(c, mc, inventory.main.get(9 + i), 4 + i % 9 * 18, 27 + i / 9 * 18);
        }
        c.getMatrices().pop();
    }

    private static void slot(DrawContext c, MinecraftClient mc, ItemStack stack, int x, int y) {
        boolean breaking = !stack.isEmpty() && stack.getMaxDamage() > 0 && (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage() <= 15;
        Ui.round(c, x, y, 17, 17, 3, breaking ? 0x90FF4F64 : 0x22FFFFFF);
        if (stack.isEmpty()) return;
        c.drawItem(stack, x + 1, y + 1);
        c.drawItemInSlot(mc.textRenderer, stack, x + 1, y + 1);
    }
}
