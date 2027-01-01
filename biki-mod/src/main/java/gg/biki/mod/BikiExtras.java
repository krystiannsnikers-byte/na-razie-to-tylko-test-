package gg.biki.mod;

import gg.biki.mod.mixin.OverlayTextureAccessor;
import gg.biki.mod.mixin.SimpleOptionAccessor;
import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Hit colour, fullbright, own time of day, waypoints and the logo in the corner. */
public final class BikiExtras {
    private static final String[] HIT_NAMES = {"czerwony (zwykły)", "zielony", "niebieski", "fioletowy", "żółty", "biały"};
    private static final int[] HIT_RGB = {0xFF0000, 0x00FF40, 0x2060FF, 0xB030FF, 0xFFE000, 0xFFFFFF};
    private static final String[] TIME_NAMES = {"z serwera", "dzień", "zachód", "noc"};
    private static final long[] TIMES = {-1, 6000, 12800, 18000};
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("biki-waypoints.properties");

    public record Waypoint(String name, int x, int y, int z) {}
    private static final List<Waypoint> POINTS = new ArrayList<>();
    private static String loadedPlace;
    private static boolean bright, hitApplied;

    private BikiExtras() {}

    static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(BikiExtras::renderPoints);
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof HandledScreen<?>) ScreenEvents.afterRender(screen).register((s, c, mx, my, delta) -> cornerLogo(c, client));
        });
    }

    /** Top right corner: in game and over chests, the inventory and every other container. */
    static void cornerLogo(DrawContext c, MinecraftClient mc) {
        BikiConfig cfg = BikiModClient.config;
        if (cfg == null || !cfg.cornerLogo || mc.player == null || mc.options.hudHidden) return;
        int w = mc.getWindow().getScaledWidth();
        c.getMatrices().push();
        c.getMatrices().translate(0f, 0f, 200f);
        Ui.round(c, w - 66, 4, 62, 22, 7, 0xB0101A14);
        Ui.logo(c, w - 55, 15, 7, 1f);
        c.drawTextWithShadow(mc.textRenderer, Text.literal("Ziple"), w - 41, 11, Ui.ACCENT);
        c.getMatrices().pop();
    }

    private static final String[] TRAILS = {"brak", "serca", "nutki", "płomienie", "gwiezdny", "niebieski ogień"};
    public static String trailName() { return TRAILS[Math.floorMod(BikiModClient.config.trail, TRAILS.length)]; }
    public static void nextTrail() { BikiModClient.config.trail = Math.floorMod(BikiModClient.config.trail + 1, TRAILS.length); BikiModClient.config.save(); }
    private static int age;
    private static boolean armorWarned;

    private static void extras(MinecraftClient mc, BikiConfig cfg) {
        age++;
        if (cfg.rainbow) gg.biki.mod.ui.Ui.ACCENT = 0xFF000000 | java.awt.Color.HSBtoRGB(age % 120 / 120f, 0.65f, 1f);
        var p = mc.player;
        if (p == null || mc.world == null) return;
        if (cfg.trail > 0 && age % 3 == 0 && (Math.abs(p.getX() - p.prevX) > 0.05 || Math.abs(p.getZ() - p.prevZ) > 0.05)) {
            var particle = switch (cfg.trail) {
                case 1 -> net.minecraft.particle.ParticleTypes.HEART;
                case 2 -> net.minecraft.particle.ParticleTypes.NOTE;
                case 3 -> net.minecraft.particle.ParticleTypes.FLAME;
                case 4 -> net.minecraft.particle.ParticleTypes.END_ROD;
                default -> net.minecraft.particle.ParticleTypes.SOUL_FIRE_FLAME;
            };
            mc.world.addParticle(particle, p.prevX, p.getY() + 0.15, p.prevZ, 0, 0.01, 0);
        }
        if (cfg.armorAlarm && age % 10 == 0) {
            int low = BikiHuds.lowestArmor(mc);
            boolean bad = low >= 0 && low <= 10;
            if (bad && !armorWarned) {
                p.sendMessage(Text.literal("\u00a7c\u26a0 Zbroja zaraz pęknie (" + low + "%)"), true);
                p.playSound(net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1f, 0.6f);
            }
            armorWarned = bad;
        }
    }

    /** Red edges that beat like a heart when you are nearly dead. */
    static void pulse(DrawContext c, MinecraftClient mc) {
        if (!BikiModClient.config.lowHpPulse || mc.player == null || mc.player.isCreative() || mc.player.getHealth() > 6 || mc.player.getHealth() <= 0) return;
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        int alpha = (int) (50 + 60 * Math.abs(Math.sin(System.currentTimeMillis() / 240.0)));
        for (int i = 0; i < 12; i++) {
            int color = (alpha * (12 - i) / 12) << 24 | 0xFF1E1E, d = i * 3;
            c.fill(d, d, w - d, d + 3, color);
            c.fill(d, h - d - 3, w - d, h - d, color);
            c.fill(d, d + 3, d + 3, h - d - 3, color);
            c.fill(w - d - 3, d + 3, w - d, h - d - 3, color);
        }
    }

    static void tick(MinecraftClient mc) {
        BikiConfig cfg = BikiModClient.config;
        extras(mc, cfg);
        if (!hitApplied) { hitApplied = true; if (cfg.hitColor != 0) applyHitColor(); }
        // A gamma far above the slider's limit lights up caves; put back to 100% when switched off.
        if (cfg.fullbright || bright) {
            ((SimpleOptionAccessor) (Object) mc.options.getGamma()).ziple$setValue(cfg.fullbright ? 16.0 : 1.0);
            bright = cfg.fullbright;
        }
        if (mc.world != null && cfg.timeMode > 0 && cfg.timeMode < TIMES.length) mc.world.setTimeOfDay(TIMES[cfg.timeMode]);
    }

    public static String hitColorName() { return HIT_NAMES[Math.floorMod(BikiModClient.config.hitColor, HIT_NAMES.length)]; }
    public static void nextHitColor() {
        BikiConfig cfg = BikiModClient.config;
        cfg.hitColor = Math.floorMod(cfg.hitColor + 1, HIT_RGB.length);
        cfg.save();
        applyHitColor();
    }
    /** The red flash of a hit player is the top half of a small texture; repaint it (stored as ABGR). */
    private static void applyHitColor() {
        var texture = ((OverlayTextureAccessor) (Object) MinecraftClient.getInstance().gameRenderer.getOverlayTexture()).ziple$texture();
        var image = texture.getImage();
        if (image == null) return;
        int rgb = HIT_RGB[Math.floorMod(BikiModClient.config.hitColor, HIT_RGB.length)];
        int abgr = 0xB2000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
        for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) image.setColor(x, y, abgr);
        texture.upload();
    }

    public static String timeName() { return TIME_NAMES[Math.floorMod(BikiModClient.config.timeMode, TIME_NAMES.length)]; }
    public static void nextTime() {
        BikiConfig cfg = BikiModClient.config;
        cfg.timeMode = Math.floorMod(cfg.timeMode + 1, TIME_NAMES.length);
        cfg.save();
    }

    // ---- waypoints, kept separately for every server or world and dimension
    private static String place(MinecraftClient mc) {
        String where = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address
                : mc.getServer() != null ? mc.getServer().getSaveProperties().getLevelName() : "?";
        return where + "|" + mc.world.getRegistryKey().getValue();
    }
    private static Properties read() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) { p.load(in); } catch (Exception ignored) {}
        return p;
    }
    public static List<Waypoint> points() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return List.of();
        String place = place(mc);
        if (!place.equals(loadedPlace)) {
            loadedPlace = place;
            POINTS.clear();
            for (String one : read().getProperty(place, "").split(";")) {
                String[] s = one.split(",");
                try { if (s.length == 4) POINTS.add(new Waypoint(s[0], Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3]))); }
                catch (NumberFormatException ignored) {}
            }
        }
        return POINTS;
    }
    private static void store() {
        Properties p = read();
        StringBuilder b = new StringBuilder();
        for (Waypoint w : POINTS) b.append(w.name()).append(',').append(w.x()).append(',').append(w.y()).append(',').append(w.z()).append(';');
        p.setProperty(loadedPlace, b.toString());
        try { Files.createDirectories(FILE.getParent()); try (OutputStream o = Files.newOutputStream(FILE)) { p.store(o, "Ziple waypoints"); } } catch (IOException ignored) {}
    }
    public static void addPoint() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || points().size() >= 20) return;
        var pos = mc.player.getBlockPos();
        int n = 1;
        for (Waypoint w : POINTS) if (w.name().startsWith("Punkt ")) try { n = Math.max(n, Integer.parseInt(w.name().substring(6)) + 1); } catch (NumberFormatException ignored) {}
        POINTS.add(new Waypoint("Punkt " + n, pos.getX(), pos.getY(), pos.getZ()));
        store();
        mc.player.sendMessage(Text.literal("Zapisano Punkt " + n), true);
    }
    public static void removeNearest() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        var here = mc.player.getPos();
        points().stream().min(java.util.Comparator.comparingDouble(w -> here.squaredDistanceTo(w.x(), w.y(), w.z())))
                .ifPresent(w -> { POINTS.remove(w); store(); });
    }
    public static void removeAll() {
        if (points().isEmpty()) return;
        POINTS.clear();
        store();
    }

    /** A name and the distance floating over each point, visible through walls; far ones are drawn closer in the same direction. */
    private static void renderPoints(WorldRenderContext context) {
        BikiConfig cfg = BikiModClient.config;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (cfg == null || !cfg.waypoints || mc.world == null || mc.options.hudHidden || context.consumers() == null) return;
        List<Waypoint> points = points();
        if (points.isEmpty()) return;
        Vec3d eye = context.camera().getPos();
        MatrixStack m = context.matrixStack();
        for (Waypoint w : points) {
            Vec3d to = new Vec3d(w.x() + 0.5, w.y() + 1.8, w.z() + 0.5).subtract(eye);
            double distance = to.length();
            if (distance < 2.5) continue; // you are standing there
            if (distance > 10) to = to.multiply(10 / distance);
            float size = 0.0028f * (float) Math.min(distance, 10); // the same size on screen at any range
            m.push();
            m.translate(to.x, to.y, to.z);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-context.camera().getYaw()));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(context.camera().getPitch()));
            m.scale(-size, -size, size);
            Text label = Text.literal("\u25c6 " + w.name() + "  " + Math.round(distance) + " m");
            mc.textRenderer.draw(label, -mc.textRenderer.getWidth(label) / 2f, 0f, 0xFF7CFFA8, false, m.peek().getPositionMatrix(),
                    context.consumers(), TextRenderer.TextLayerType.SEE_THROUGH, 0x80000000, 0xF000F0);
            m.pop();
        }
    }
}
