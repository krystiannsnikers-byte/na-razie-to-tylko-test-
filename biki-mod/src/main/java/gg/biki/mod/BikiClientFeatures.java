package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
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
    public static boolean breakSounds = true;
    public static final int HIT = 0, PLACE = 1, KEY = 2, BREAK = 3;
    private static final String[] IDS = {"hit", "place", "key", "break"};
    private static final float[] volumes = {0.2f, 0.2f, 0.2f, 0.2f};
    private static final int[] styles = {0, 0, 0, 0};
    private static final int[] pitches = {2, 2, 2, 2};
    private static final float[] PITCH = {0.5f, 0.75f, 1.0f, 1.25f, 1.6f, 2.0f};
    private static final String[] STYLES = {"klik", "hat", "pling", "dzwonek", "bas", "exp", "kowadło", "szkło", "drewno", "kryształ", "pop", "strzał",
            "uwu", "owo", "miau", "bonk", "boing", "moneta", "bąbelek", "laser", "pięść", "thock", "piszczek", "krytyk",
            "ding", "kropla", "8-bit", "świst", "dzwoneczki", "pstryk", "bum", "harfa"};
    /** Our own sound files, in the order of the names after the twelve vanilla ones. */
    private static final String[] OWN = {"uwu", "owo", "miau", "bonk", "boing", "moneta", "babelek", "laser", "piesc", "thock", "piszczek", "krytyk",
            "ding", "krople", "osiembit", "swist", "dzwoneczek", "pstryk", "bum", "harfa"};
    private static net.minecraft.util.math.BlockPos mining;
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("biki-sounds.properties");
    private static boolean loaded;
    private static boolean w,a,s,d,jump,sprint,attack,use;
    private static boolean hitboxesApplied;
    private static boolean appliedHitboxes;
    private BikiClientFeatures() {}

    private static void load() {
        if (loaded) return; loaded = true; Properties p = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG)) { p.load(in); 
            for (int i = 0; i < 4; i++) {
                try {
                    volumes[i] = Math.max(0f, Math.min(1f, Float.parseFloat(p.getProperty(IDS[i] + "Volume", p.getProperty("volume", "0.2")))));
                    styles[i] = Math.max(0, Math.min(STYLES.length - 1, Integer.parseInt(p.getProperty(IDS[i] + "Style", p.getProperty("style", "0")))));
                    pitches[i] = Math.max(0, Math.min(5, Integer.parseInt(p.getProperty(IDS[i] + "Pitch", "2"))));
                } catch (NumberFormatException ignored) {}
            }
            keyboardSounds = Boolean.parseBoolean(p.getProperty("keyboardSounds", "true"));
            mouseSounds = Boolean.parseBoolean(p.getProperty("mouseSounds", "true"));
            hitSounds = Boolean.parseBoolean(p.getProperty("hitSounds", "true"));
            placeSounds = Boolean.parseBoolean(p.getProperty("placeSounds", "true"));
            hitboxes = Boolean.parseBoolean(p.getProperty("hitboxes", "false"));
            breakSounds = Boolean.parseBoolean(p.getProperty("breakSounds", "true")); } catch (Exception ignored) {}
    }
    public static void save() {
        load();
        try {
            Files.createDirectories(CONFIG.getParent());
            Properties p = new Properties();
            for (int i = 0; i < 4; i++) {
                p.setProperty(IDS[i] + "Volume", Float.toString(volumes[i]));
                p.setProperty(IDS[i] + "Style", Integer.toString(styles[i]));
                p.setProperty(IDS[i] + "Pitch", Integer.toString(pitches[i]));
            }
            p.setProperty("keyboardSounds", Boolean.toString(keyboardSounds));
            p.setProperty("mouseSounds", Boolean.toString(mouseSounds));
            p.setProperty("hitSounds", Boolean.toString(hitSounds));
            p.setProperty("placeSounds", Boolean.toString(placeSounds));
            p.setProperty("hitboxes", Boolean.toString(hitboxes));
            p.setProperty("breakSounds", Boolean.toString(breakSounds));
            try (OutputStream out = Files.newOutputStream(CONFIG)) { p.store(out, "BIKI sound and client feature settings"); }
        } catch (IOException ignored) {}
    }
    /** Volume goes 0, 20 ... 100 percent and then wraps. */
    public static void nextVolume(int kind) { load(); volumes[kind] = ((Math.round(volumes[kind] * 5f) + 1) % 6) / 5f; save(); }
    public static void nextStyle(int kind) { load(); styles[kind] = (styles[kind] + 1) % STYLES.length; save(); preview(kind); }
    public static void nextPitch(int kind) { load(); pitches[kind] = (pitches[kind] + 1) % PITCH.length; save(); preview(kind); }
    public static int volumePercent(int kind) { load(); return Math.round(volumes[kind] * 100f); }
    public static int pitchPercent(int kind) { load(); return Math.round(PITCH[pitches[kind]] * 100f); }
    public static String styleName(int kind) { load(); return STYLES[styles[kind]]; }
    public static void preview(int kind) { play(MinecraftClient.getInstance(), kind); }
    private static net.minecraft.sound.SoundEvent sound(int style) {
        if (style >= 12) return net.minecraft.sound.SoundEvent.of(Identifier.of("biki_mod", OWN[style - 12]));
        return switch (style) {
            case 1 -> SoundEvents.BLOCK_NOTE_BLOCK_HAT.value();
            case 2 -> SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
            case 3 -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
            case 4 -> SoundEvents.BLOCK_NOTE_BLOCK_BASS.value();
            case 5 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 6 -> SoundEvents.BLOCK_ANVIL_LAND;
            case 7 -> SoundEvents.BLOCK_GLASS_BREAK;
            case 8 -> SoundEvents.BLOCK_WOOD_BREAK;
            case 9 -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
            case 10 -> SoundEvents.ENTITY_ITEM_PICKUP;
            case 11 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            default -> SoundEvents.UI_BUTTON_CLICK.value();
        };
    }
    private static void play(MinecraftClient mc, int kind) {
        if (mc.player == null || volumes[kind] <= 0f) return;
        mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(sound(styles[kind]), PITCH[pitches[kind]], volumes[kind]));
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
        // A block counts as broken when the one being mined turns into air.
        if (mining != null && mc.world.getBlockState(mining).isAir()) { if (breakSounds) play(mc, BREAK); mining = null; }
        if (nl && mc.crosshairTarget instanceof BlockHitResult target && !mc.world.getBlockState(target.getBlockPos()).isAir()) mining = target.getBlockPos();
        else if (!nl) mining = null;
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

    /** Called for every left click made while playing. */
    static void hit() { load(); if (hitSounds) play(MinecraftClient.getInstance(), HIT); }

    static void register() {
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (world.isClient() && player == mc.player && player.getStackInHand(hand).getItem() instanceof BlockItem) {
                load();
                if (placeSounds) play(mc, PLACE);
            }
            return net.minecraft.util.ActionResult.PASS;
        });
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
