package gg.biki.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.MinecraftClient;
import java.util.UUID;

public final class BikiModClient implements ClientModInitializer {
    public static BikiConfig config; public static BikiApi api; public static PlayerCache players;
    public static boolean showLogo = true; public static boolean hudEnabled = true; public static boolean performanceEnabled = true;
    public static boolean keystrokesEnabled = true; public static boolean cpsEnabled = true; public static boolean customCrosshairEnabled = false;
    private static boolean performanceApplied = false;
    private static KeyBinding hubKey;
    private static KeyBinding zoomKey;
    private static KeyBinding lookKey;
    private static KeyBinding pointKey;
    private static double zoom = 1.0;
    private static long zoomTime;

    /** Field of view multiplier: eases towards a quarter while the zoom key is held. */
    public static double zoomFactor() {
        boolean held = zoomKey != null && config != null && config.zoomEnabled && held(zoomKey);
        long now = System.nanoTime();
        double step = Math.min(1.0, (now - zoomTime) / 1.0e9 * 14.0);
        zoomTime = now;
        zoom += ((held ? 1.0 / config.zoomLevel : 1.0) - zoom) * step;
        return zoom;
    }

    /**
     * Whether the key of a binding is physically down. The game gives a key to only one binding, and C is also
     * the creative "save toolbar" key, so asking the binding itself could miss the press.
     */
    private static boolean held(KeyBinding binding) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (binding == null || binding.isUnbound() || mc.currentScreen != null) return false;
        InputUtil.Key key = InputUtil.fromTranslationKey(binding.getBoundKeyTranslationKey());
        long window = mc.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.KEYSYM) return InputUtil.isKeyPressed(window, key.getCode());
        if (key.getCategory() == InputUtil.Type.MOUSE) return GLFW.glfwGetMouseButton(window, key.getCode()) == GLFW.GLFW_PRESS;
        return binding.isPressed();
    }
    static KeyBinding zoomKey() { return zoomKey; }
    static KeyBinding lookKey() { return lookKey; }

    public static boolean online() { return config != null && config.connected() && api != null; }
    public static void setHudEnabled(boolean value) { hudEnabled = value; config.hudEnabled = value; config.save(); }
    public static void setShowLogo(boolean value) { showLogo = value; config.showLogo = value; config.save(); }
    public static void setPerformanceEnabled(boolean value) {
        performanceEnabled = value;
        if (config != null) { config.performanceEnabled = value; config.save(); }
        if (value) {
            BikiPerformance.Preset preset;
            try { preset = BikiPerformance.Preset.valueOf(config == null || config.performancePreset == null ? "LOW" : config.performancePreset); }
            catch (IllegalArgumentException ignored) { preset = BikiPerformance.Preset.LOW; }
            performanceApplied = applyPerformancePreset(preset);
        } else { BikiPerformance.restore(net.minecraft.client.MinecraftClient.getInstance()); performanceApplied = false; }
    }
    public static void setKeystrokesEnabled(boolean value) { keystrokesEnabled = value; config.keystrokesEnabled = value; config.save(); }
    public static void setCpsEnabled(boolean value) { cpsEnabled = value; config.cpsEnabled = value; config.save(); }
    public static void setCustomCrosshairEnabled(boolean value) { customCrosshairEnabled = value; config.customCrosshairEnabled = value; config.save(); }
    public static boolean applyPerformancePreset(BikiPerformance.Preset preset) {
        boolean ok = BikiPerformance.apply(MinecraftClient.getInstance(), preset);
        if (ok && config != null) { performanceEnabled = true; config.performanceEnabled = true; config.performancePreset = preset.name(); config.save(); }
        return ok;
    }
    public static UUID self() {
        if (config == null || config.uuid == null || config.uuid.isBlank()) return null;
        try {
            String h = config.uuid.trim();
            return UUID.fromString(h.contains("-") ? h : h.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
        } catch (IllegalArgumentException ignored) { return null; }
    }

    @Override public void onInitializeClient() {
        config = BikiConfig.load();
        BikiCapFeature.register();
        BikiExtras.register();
        ClientTickEvents.END_CLIENT_TICK.register(BikiExtras::tick);
        BikiWidgets.register();
        BikiHuds.register();
        BikiClientFeatures.register();
        BikiOutline.register();
        ClientTickEvents.END_CLIENT_TICK.register(BikiHuds::tick);
        ClientTickEvents.END_CLIENT_TICK.register(BikiWidgets::tick);
        ClientTickEvents.END_CLIENT_TICK.register(BikiTnt::tick);
        ClientTickEvents.END_CLIENT_TICK.register(BikiEmote::tick);
        hudEnabled = config.hudEnabled; showLogo = true; performanceEnabled = config.performanceEnabled;
        keystrokesEnabled = config.keystrokesEnabled; cpsEnabled = config.cpsEnabled; customCrosshairEnabled = config.customCrosshairEnabled;
        if (config.connected()) { api = new BikiApi(config); players = new PlayerCache(api); }
        BikiSmokeTest.register();
        BikiMenus.register();
        hubKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.biki_mod.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.biki_mod"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.biki_mod.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.biki_mod"));
        lookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.biki_mod.freelook", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.biki_mod"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!Boolean.getBoolean("biki.smoke")) BikiFreeLook.set(mc, config.freeLook && held(lookKey)); });
        pointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.biki_mod.waypoint", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.biki_mod"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { while (pointKey.wasPressed()) if (config.waypoints) BikiExtras.addPoint(); });
        BikiTheme.apply();
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> { BikiHud.render(drawContext); });
        ClientTickEvents.END_CLIENT_TICK.register((MinecraftClient mc) -> {
            while (hubKey.wasPressed()) {
                if (mc.player != null && mc.world != null && mc.getNetworkHandler() != null) mc.setScreen(new BikiHubScreen());
            }
            if (BikiMenus.isForeignTitle(mc)) mc.setScreen(new BikiTitleScreen());
            BikiHud.tick(mc);
            BikiClientFeatures.tick(mc);
            if (performanceEnabled && !performanceApplied && mc.world != null) {
                BikiPerformance.Preset preset;
                try { preset = BikiPerformance.Preset.valueOf(config.performancePreset == null ? "LOW" : config.performancePreset); }
                catch (IllegalArgumentException ignored) { preset = BikiPerformance.Preset.LOW; }
                BikiPerformance.apply(mc, preset);
                performanceApplied = true;
            }
            if (online()) players.tick(mc);
        });
    }
}
