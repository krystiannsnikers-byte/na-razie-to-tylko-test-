package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;\nimport net.fabricmc.loader.api.FabricLoader;\nimport java.io.*;\nimport java.nio.file.*;\nimport java.util.Properties;

/** Optional local feedback sounds and client-side hitbox switch. */
public final class BikiClientFeatures {
    public static boolean keyboardSounds = true;
    public static boolean mouseSounds = true;
    public static boolean hitSounds = true;
    public static boolean placeSounds = true;
    public static boolean hitboxes = false;\n    public static float soundVolume = 0.18f;\n    public static int soundStyle = 0;\n    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("biki-sounds.properties");\n    private static boolean loaded;
    private static boolean w,a,s,d,jump,sprint,attack,use;
    private static boolean hitboxesApplied;
    private static boolean appliedHitboxes;
    private BikiClientFeatures() {}

    private static void load() {\n        if (loaded) return; loaded = true; Properties p = new Properties();\n        try (InputStream in = Files.newInputStream(CONFIG)) { p.load(in); soundVolume = Math.max(0f, Math.min(1f, Float.parseFloat(p.getProperty("volume", "0.18")))); soundStyle = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("style", "0")))); } catch (Exception ignored) {}\n    }\n    private static void save() { load(); try { Files.createDirectories(CONFIG.getParent()); Properties p = new Properties(); p.setProperty("volume", Float.toString(soundVolume)); p.setProperty("style", Integer.toString(soundStyle)); try (OutputStream out = Files.newOutputStream(CONFIG)) { p.store(out, "BIKI sound settings"); } } catch (IOException ignored) {} }\n    public static void changeVolume(float delta) { load(); soundVolume = Math.max(0f, Math.min(1f, soundVolume + delta)); save(); }\n    public static void nextStyle() { load(); soundStyle = (soundStyle + 1) % 3; save(); }\n    public static String styleName() { load(); return switch (soundStyle) { case 1 -> "MECHANICZNY"; case 2 -> "MIĘKKI"; default -> "KLASYCZNY"; }; }\n    private static void play(MinecraftClient mc, boolean keyboard) {\n        if (mc.player == null || soundVolume <= 0f) return;\n        var sound = soundStyle == 1 ? SoundEvents.BLOCK_NOTE_BLOCK_HAT.value() : soundStyle == 2 ? SoundEvents.BLOCK_NOTE_BLOCK_PLING.value() : SoundEvents.UI_BUTTON_CLICK.value();\n        float pitch = soundStyle == 1 ? 1.65f : soundStyle == 2 ? 1.25f : keyboard ? 1.5f : 1.1f;\n        mc.player.playSound(sound, soundVolume, pitch);\n    }\n\n    public static void tick(MinecraftClient mc) {\n        load();
        if (mc.player == null) {
            w=a=s=d=jump=sprint=attack=use=false;
            return;
        }
        boolean nw=mc.options.forwardKey.isPressed(), na=mc.options.leftKey.isPressed();
        boolean ns=mc.options.backKey.isPressed(), nd=mc.options.rightKey.isPressed();
        boolean nj=mc.options.jumpKey.isPressed(), nr=mc.options.sprintKey.isPressed();
        boolean nl=mc.options.attackKey.isPressed(), nu=mc.options.useKey.isPressed();
        if (keyboardSounds && (nw&&!w || na&&!a || ns&&!s || nd&&!d || nj&&!jump || nr&&!sprint))
            play(mc, true);
        if (mouseSounds && nl&&!attack) {
            if (hitSounds) play(mc, false);
            else play(mc, false);
        }
        if (mouseSounds && nu&&!use) {
            if (placeSounds && mc.crosshairTarget instanceof BlockHitResult
                    && mc.player.getMainHandStack().getItem() instanceof BlockItem) {
                play(mc, false);
            } else play(mc, false);
        }
        w=nw; a=na; s=ns; d=nd; jump=nj; sprint=nr; attack=nl; use=nu;
        if (!hitboxesApplied || appliedHitboxes != hitboxes) {
            mc.getEntityRenderDispatcher().setRenderHitboxes(hitboxes);
            appliedHitboxes = hitboxes;
            hitboxesApplied = true;
        }
    }

    public static void click(MinecraftClient mc) {
        if (mc != null && mc.player != null && mouseSounds)
            play(mc, false);
    }
}
