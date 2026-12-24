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

    static void render(DrawContext c, MinecraftClient mc, int x, int y) {
        BikiConfig cfg = BikiModClient.config;
        if (cfg.clockShown) y = line(c, mc, x, y, "Godzina", LocalTime.now().format(CLOCK));
        if (cfg.sessionShown) {
            long minutes = (System.currentTimeMillis() - STARTED) / 60000;
            y = line(c, mc, x, y, "Grasz", (minutes / 60) + " h " + (minutes % 60) + " min");
        }
        if (cfg.speedShown) y = line(c, mc, x, y, "Prędkość", String.format(Locale.ROOT, "%.1f m/s", speed));
        if (cfg.biomeShown && mc.world != null) {
            String biome = mc.world.getBiome(mc.player.getBlockPos()).getKey()
                    .map(k -> Text.translatable("biome." + k.getValue().getNamespace() + "." + k.getValue().getPath()).getString()).orElse("?");
            y = line(c, mc, x, y, "Biom", biome);
        }
        if (cfg.comboShown && combo > 1) y = line(c, mc, x, y, "Combo", "x" + combo);
        if (cfg.countsShown) {
            int ix = x;
            for (Item item : COUNTED) {
                int count = mc.player.getInventory().count(item);
                if (count == 0) continue;
                BikiHud.panel(c, ix, y, 22 + mc.textRenderer.getWidth("" + count) + 6, 20);
                c.drawItem(new ItemStack(item), ix + 4, y + 2);
                c.drawTextWithShadow(mc.textRenderer, Text.literal("" + count), ix + 23, y + 6, Ui.TEXT);
                ix += 31 + mc.textRenderer.getWidth("" + count);
            }
        }
    }

    private static int line(DrawContext c, MinecraftClient mc, int x, int y, String label, String value) {
        int lw = mc.textRenderer.getWidth(label);
        BikiHud.panel(c, x, y, lw + mc.textRenderer.getWidth(value) + 20, 16);
        c.drawTextWithShadow(mc.textRenderer, Text.literal(label), x + 8, y + 4, 0xFFB99BFF);
        c.drawTextWithShadow(mc.textRenderer, Text.literal(value), x + 13 + lw, y + 4, Ui.TEXT);
        return y + 19;
    }
}
