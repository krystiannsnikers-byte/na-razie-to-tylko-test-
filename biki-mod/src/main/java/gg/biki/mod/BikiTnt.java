package gg.biki.mod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Countdown above lit TNT. Every server sets its own fuse and many never tell the client,
 * so the timer watches how long TNT really lasts there and uses that for the next one.
 */
final class BikiTnt {
    private static final class Lit {
        final TntEntity tnt;
        final int firstFuse;
        int age;
        Lit(TntEntity tnt) { this.tnt = tnt; this.firstFuse = tnt.getFuse(); }
    }
    private static final Map<Integer, Lit> LIT = new HashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("biki-tnt.properties");
    private static final Properties LEARNED = new Properties();
    private static boolean loaded;
    private static Object world;
    private static int nearest = -1;
    private BikiTnt() {}

    /** Ticks left on the closest TNT within 16 blocks, or -1. */
    static int nearest() { return nearest; }

    private static String server(MinecraftClient mc) {
        return mc.getCurrentServerEntry() == null ? "swiat" : mc.getCurrentServerEntry().address.toLowerCase(Locale.ROOT);
    }
    private static int[] samples(String server) {
        if (!loaded) {
            loaded = true;
            try (InputStream in = Files.newInputStream(FILE)) { LEARNED.load(in); } catch (Exception ignored) {}
        }
        try { return Arrays.stream(LEARNED.getProperty(server, "").split(",")).filter(s -> !s.isEmpty()).mapToInt(Integer::parseInt).toArray(); }
        catch (NumberFormatException e) { return new int[0]; }
    }
    private static void learn(String server, int ticks) {
        int[] old = samples(server);
        StringBuilder s = new StringBuilder(String.valueOf(ticks));
        for (int i = 0; i < Math.min(old.length, 6); i++) s.append(',').append(old[i]);
        LEARNED.setProperty(server, s.toString());
        try { Files.createDirectories(FILE.getParent()); try (OutputStream o = Files.newOutputStream(FILE)) { LEARNED.store(o, "TNT fuse seen on each server, in ticks"); } } catch (Exception ignored) {}
    }
    /** Middle value of what was seen lately, so one odd explosion does not spoil it. */
    private static int usual(String server) {
        int[] s = samples(server);
        if (s.length == 0) return -1;
        Arrays.sort(s);
        return s[s.length / 2];
    }

    private static void clear() {
        for (Lit l : LIT.values()) { l.tnt.setCustomName(null); l.tnt.setCustomNameVisible(false); }
        LIT.clear();
    }

    static void tick(MinecraftClient mc) {
        nearest = -1;
        if (mc.world == null || mc.player == null || mc.world != world) { LIT.clear(); world = mc.world; if (mc.world == null || mc.player == null) return; }
        if (!BikiModClient.config.tntTimer) { clear(); return; }
        String server = server(mc);
        for (Iterator<Lit> it = LIT.values().iterator(); it.hasNext(); ) {
            Lit l = it.next();
            if (!l.tnt.isRemoved()) continue;
            // Only what blew up close by counts: far TNT also vanishes when it just leaves your view.
            if (l.age >= 10 && l.age <= 200 && l.tnt.squaredDistanceTo(mc.player) < 40 * 40) learn(server, l.age);
            it.remove();
        }
        for (Entity entity : mc.world.getEntities()) if (entity instanceof TntEntity tnt) LIT.putIfAbsent(tnt.getId(), new Lit(tnt));
        int usual = usual(server);
        double best = 16 * 16;
        for (Lit l : LIT.values()) {
            l.age++;
            // A fuse that is clearly not the normal 80 was sent by the server, so trust it.
            boolean told = l.firstFuse < 74 || l.firstFuse > 80;
            int left = told || usual < 0 ? l.tnt.getFuse() : Math.max(0, usual - l.age);
            Formatting color = left > 40 ? Formatting.GREEN : left > 20 ? Formatting.YELLOW : Formatting.RED;
            String mark = told ? "" : usual < 0 ? " ?" : "";
            l.tnt.setCustomName(Text.literal(seconds(left) + mark).formatted(color, Formatting.BOLD));
            l.tnt.setCustomNameVisible(true);
            double distance = l.tnt.squaredDistanceTo(mc.player);
            if (distance < best) { best = distance; nearest = left; }
        }
    }

    static String seconds(int ticks) { return String.format(Locale.ROOT, "%.1f s", Math.max(0, ticks) / 20f); }
}
