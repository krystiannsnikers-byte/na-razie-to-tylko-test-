package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/** Optional local feedback sounds and client-side hitbox switch. */
public final class BikiClientFeatures {
    public static boolean keyboardSounds = true;
    public static boolean mouseSounds = true;
    public static boolean hitSounds = true;
    public static boolean placeSounds = true;
    public static boolean hitboxes = false;
    public static final int HIT = 0, PLACE = 1, KEY = 2;
    private static final String[] IDS = {"hit", "place", "key"};
    private static final float[] volumes = {0.2f, 0.2f, 0.2f};
    private static final int[] styles = {0, 0, 0};
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("biki-sounds.properties");
    private static boolean loaded;
    private static boolean w,a,s,d,jump,sprint,attack,use;
    private static boolean hitboxesApplied;
    private static boolean appliedHitboxes;
    private BikiClientFeatures() {}

    private static void load() {
        if (loaded) return; loaded = true; Properties p = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG)) { p.load(in); 
            for (int i = 0; i < 3; i++) {
                try {
                    volumes[i] = Math.max(0f, Math.min(1f, Float.parseFloat(p.getProperty(IDS[i] + "Volume", p.getProperty("volume", "0.2")))));
                    styles[i] = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty(IDS[i] + "Style", p.getProperty("style", "0")))));
                } catch (NumberFormatException ignored) {}
            }
            keyboardSounds = Boolean.parseBoolean(p.getProperty("keyboardSounds", "true"));
            mouseSounds = Boolean.parseBoolean(p.getProperty("mouseSounds", "true"));
            hitSounds = Boolean.parseBoolean(p.getProperty("hitSounds", "true"));
            placeSounds = Boolean.parseBoolean(p.getProperty("placeSounds", "true"));
            hitboxes = Boolean.parseBoolean(p.getProperty("hitboxes", "false")); } catch (Exception ignored) {}
    }
    public static void save() {
        load();
        try {
            Files.createDirectories(CONFIG.getParent());
            Properties p = new Properties();
            for (int i = 0; i < 3; i++) {
                p.setProperty(IDS[i] + "Volume", Float.toString(volumes[i]));
                p.setProperty(IDS[i] + "Style", Integer.toString(styles[i]));
            }
            p.setProperty("keyboardSounds", Boolean.toString(keyboardSounds));
            p.setProperty("mouseSounds", Boolean.toString(mouseSounds));
            p.setProperty("hitSounds", Boolean.toString(hitSounds));
            p.setProperty("placeSounds", Boolean.toString(placeSounds));
            p.setProperty("hitboxes", Boolean.toString(hitboxes));
            try (OutputStream out = Files.newOutputStream(CONFIG)) { p.store(out, "BIKI sound and client feature settings"); }
        } catch (IOException ignored) {}
    }
    /** Volume goes 0, 20 ... 100 percent and then wraps. */
    public static void nextVolume(int kind) { load(); volumes[kind] = ((Math.round(volumes[kind] * 5f) + 1) % 6) / 5f; save(); }
    public static void nextStyle(int kind) { load(); styles[kind] = (styles[kind] + 1) % 3; save(); }
    public static int volumePercent(int kind) { load(); return Math.round(volumes[kind] * 100f); }
    public static String styleName(int kind) { load(); return switch (styles[kind]) { case 1 -> "MECHANICZNY"; case 2 -> "MIĘKKI"; default -> "KLASYCZNY"; }; }
    private static void play(MinecraftClient mc, int kind) {
        if (mc.player == null || volumes[kind] <= 0f) return;
        int style = styles[kind];
        var sound = style == 1 ? SoundEvents.BLOCK_NOTE_BLOCK_HAT.value() : style == 2 ? SoundEvents.BLOCK_NOTE_BLOCK_PLING.value() : SoundEvents.UI_BUTTON_CLICK.value();
        float pitch = style == 1 ? 1.65f : style == 2 ? 1.25f : kind == KEY ? 1.5f : 1.1f;
        mc.player.playSound(sound, volumes[kind], pitch);
    }

    public static void tick(MinecraftClient mc) {
        load();
        if (mc.player == null) {
            w=a=s=d=jump=sprint=attack=use=false;
            return;
        }
        boolean nw=mc.options.forwardKey.isPressed(), na=mc.options.leftKey.isPressed();
        boolean ns=mc.options.backKey.isPressed(), nd=mc.options.rightKey.isPressed();
        boolean nj=mc.options.jumpKey.isPressed(), nr=mc.options.sprintKey.isPressed();
        boolean nl=mc.options.attackKey.isPressed(), nu=mc.options.useKey.isPressed();
        if (keyboardSounds && (nw&&!w || na&&!a || ns&&!s || nd&&!d || nj&&!jump || nr&&!sprint))
            play(mc, KEY);
        if (hitSounds && nl && !attack) play(mc, HIT);
        if (placeSounds && nu && !use
                && mc.crosshairTarget instanceof BlockHitResult
                && mc.player.getMainHandStack().getItem() instanceof BlockItem) play(mc, PLACE);
        var p = mc.player;
        if (BikiModClient.config.autoSprint && mc.currentScreen == null && p.input.movementForward > 0 && !p.isSneaking()
                && !p.isUsingItem() && !p.horizontalCollision && !p.hasStatusEffect(StatusEffects.BLINDNESS)
                && (p.getHungerManager().getFoodLevel() > 6 || p.getAbilities().allowFlying)) p.setSprinting(true);
        w=nw; a=na; s=ns; d=nd; jump=nj; sprint=nr; attack=nl; use=nu;
        if (!hitboxesApplied || appliedHitboxes != hitboxes) {
            mc.getEntityRenderDispatcher().setRenderHitboxes(hitboxes);
            appliedHitboxes = hitboxes;
            hitboxesApplied = true;
        }
    }

    public static void click(MinecraftClient mc) {
        if (mc != null && mc.player != null && mouseSounds)
            play(mc, KEY);
    }

    /** Sends Windows media-session keys; Spotify desktop responds when it is running. */
    private static void mediaKey(int virtualKey) {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) return;
        String script = "Add-Type -TypeDefinition 'using System; using System.Runtime.InteropServices; public class BikiMediaKey { [DllImport(\"user32.dll\")] public static extern void keybd_event(byte key, byte scan, uint flags, UIntPtr extra); }'; "
                + "[BikiMediaKey]::keybd_event([byte]" + virtualKey + ",[byte]0,[uint32]0,[UIntPtr]::Zero); "
                + "[BikiMediaKey]::keybd_event([byte]" + virtualKey + ",[byte]0,[uint32]2,[UIntPtr]::Zero)";
        try {
            new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", script).start();
        } catch (IOException ignored) {
            // Media controls are optional; the game must remain stable if PowerShell is unavailable.
        }
    }

    public static void spotifyPlayPause() { mediaKey(0xB3); }
    public static void spotifyNext() { mediaKey(0xB0); }
    public static void spotifyPrevious() { mediaKey(0xB1); }
}
