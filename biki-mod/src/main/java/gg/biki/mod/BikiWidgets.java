package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Extra HUD panels under the coordinates: clock, speed, biome, session time, combo and item counts. */
public final class BikiWidgets {
    private static final long STARTED = System.currentTimeMillis();
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final Item[] COUNTED = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.ARROW};
    private static int combo, lastHurt;
    private static long lastHit;
    private static double speed, lastX, lastZ;

    private BikiWidgets() {}

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player && entity instanceof LivingEntity living && living.hurtTime == 0) {
                combo++;
                lastHit = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null) { combo = 0; return; }
        if (mc.player.hurtTime > lastHurt) combo = 0;
        lastHurt = mc.player.hurtTime;
        if (System.currentTimeMillis() - lastHit > 3000) combo = 0;
        double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
        double now = Math.sqrt(dx * dx + dz * dz) * 20.0;
        speed = now > 100 ? 0 : speed * 0.6 + now * 0.4;
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();
    }

    private record Row(String[] icon, String value, String extra) {}

    /** One card: FPS and ping on top, a line for every other enabled reading, item counts at the bottom. */
    static void card(DrawContext c, MinecraftClient mc, int x, int y, int ping) {
        BikiConfig cfg = BikiModClient.config;
        List<Row> rows = new ArrayList<>();
        if (cfg.coordsShown) {
            var pos = mc.player.getBlockPos();
            String facing = switch (mc.player.getHorizontalFacing()) { case NORTH -> "N"; case SOUTH -> "S"; case WEST -> "W"; default -> "E"; };
            rows.add(new Row(Ui.PIN, pos.getX() + " / " + pos.getY() + " / " + pos.getZ(), facing));
        }
        if (cfg.clockShown) rows.add(new Row(Ui.GEAR, LocalTime.now().format(CLOCK), ""));
        if (cfg.sessionShown) {
            long minutes = (System.currentTimeMillis() - STARTED) / 60000;
            rows.add(new Row(Ui.NOTE, (minutes / 60) + " h " + (minutes % 60) + " min", ""));
        }
        if (cfg.speedShown) rows.add(new Row(Ui.RUN, String.format(Locale.ROOT, "%.1f m/s", speed), ""));
        if (cfg.biomeShown && mc.world != null) {
            String biome = mc.world.getBiome(mc.player.getBlockPos()).getKey()
                    .map(k -> Text.translatable("biome." + k.getValue().getNamespace() + "." + k.getValue().getPath()).getString()).orElse("?");
            rows.add(new Row(Ui.GLOBE, biome, ""));
        }
        if (cfg.tntTimer && BikiTnt.nearest() >= 0) rows.add(new Row(Ui.TNT, "TNT " + BikiTnt.seconds(BikiTnt.nearest()), "!"));
        if (cfg.comboShown && combo > 1) rows.add(new Row(Ui.SWORD, "Combo", "x" + combo));
        List<ItemStack> items = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        if (cfg.countsShown) {
            for (Item item : COUNTED) {
                int count = mc.player.getInventory().count(item);
                if (count > 0) { items.add(new ItemStack(item)); counts.add(count); }
            }
        }
        boolean header = cfg.fpsShown || cfg.pingShown;
        if (!header && rows.isEmpty() && items.isEmpty()) return;

        int width = 118;
        for (Row row : rows) width = Math.max(width, mc.textRenderer.getWidth(row.value() + row.extra()) + 36);
        int itemsWidth = 8;
        for (int count : counts) itemsWidth += 24 + mc.textRenderer.getWidth(String.valueOf(count));
        width = Math.max(width, itemsWidth);
        int height = (header ? 20 : 3) + rows.size() * 14 + (items.isEmpty() ? 0 : 20) + 3;
        BikiHud.panel(c, x, y, width, height);
        if (header) {
            Ui.round(c, x + 2, y + 2, width - 4, 16, 5, BikiTheme.accent(224));
            if (cfg.fpsShown) c.drawTextWithShadow(mc.textRenderer, Text.literal(mc.getCurrentFps() + " FPS"), x + 8, y + 6, 0xFFFFFFFF);
            if (cfg.pingShown) {
                String ms = (ping < 0 ? "--" : ping) + " ms";
                int color = ping < 0 ? 0xFFDDD6EE : ping < 80 ? 0xFF8CFFC0 : ping < 160 ? 0xFFFFD877 : 0xFFFF8A9A;
                c.drawTextWithShadow(mc.textRenderer, Text.literal(ms), x + width - 8 - mc.textRenderer.getWidth(ms), y + 6, color);
            }
        }
        int line = y + (header ? 21 : 4);
        for (Row row : rows) {
            Ui.icon(c, row.icon(), x + 8, line + 2, 1, BikiTheme.light());
            c.drawTextWithShadow(mc.textRenderer, Text.literal(row.value()), x + 22, line + 3, Ui.TEXT);
            if (!row.extra().isEmpty()) c.drawTextWithShadow(mc.textRenderer, Text.literal(row.extra()), x + width - 8 - mc.textRenderer.getWidth(row.extra()), line + 3, BikiTheme.light());
            line += 14;
        }
        int ix = x + 6;
        for (int i = 0; i < items.size(); i++) {
            String count = String.valueOf(counts.get(i));
            c.drawItem(items.get(i), ix, line + 2);
            c.drawTextWithShadow(mc.textRenderer, Text.literal(count), ix + 18, line + 7, Ui.TEXT);
            ix += 24 + mc.textRenderer.getWidth(count);
        }
    }
}
