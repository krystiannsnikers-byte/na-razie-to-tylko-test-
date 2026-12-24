package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** TNT timer: a countdown above every lit TNT and the nearest one in the HUD card. */
public final class BikiTnt {
    private static final Set<TntEntity> LABELLED = new HashSet<>();
    private static int nearest = -1;
    private BikiTnt() {}

    /** Ticks left on the closest TNT within 16 blocks, or -1. */
    static int nearest() { return nearest; }

    static void tick(MinecraftClient mc) {
        nearest = -1;
        if (mc.world == null || mc.player == null) { LABELLED.clear(); return; }
        if (!BikiModClient.config.tntTimer) {
            for (TntEntity tnt : LABELLED) { tnt.setCustomName(null); tnt.setCustomNameVisible(false); }
            LABELLED.clear();
            return;
        }
        double best = 16 * 16;
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof TntEntity tnt)) continue;
            int fuse = tnt.getFuse();
            Formatting color = fuse > 40 ? Formatting.GREEN : fuse > 20 ? Formatting.YELLOW : Formatting.RED;
            tnt.setCustomName(Text.literal(seconds(fuse)).formatted(color, Formatting.BOLD));
            tnt.setCustomNameVisible(true);
            LABELLED.add(tnt);
            double distance = tnt.squaredDistanceTo(mc.player);
            if (distance < best) { best = distance; nearest = fuse; }
        }
        LABELLED.removeIf(Entity::isRemoved);
    }

    static String seconds(int ticks) { return String.format(Locale.ROOT, "%.1f s", Math.max(0, ticks) / 20f); }
}
