package gg.biki.mod;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.ScreenshotRecorder;
import java.util.ArrayList;
import java.util.List;

/** Only runs with -Dbiki.smoke=true (the build server): walks through the mod and saves screenshots. */
final class BikiSmokeTest {
    private static final List<Runnable> STEPS = new ArrayList<>();
    private static int wait = 100, step, splashShots;

    private BikiSmokeTest() {}

    private static void shot(MinecraftClient mc, String name) {
        ScreenshotRecorder.saveScreenshot(mc.runDirectory, name + ".png", mc.getFramebuffer(), message -> {});
    }
    private static void then(int ticks, Runnable run) {
        STEPS.add(() -> { run.run(); wait = ticks; });
    }

    static void register() {
        if (!Boolean.getBoolean("biki.smoke")) return;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.getOverlay() instanceof SplashOverlay) {
                if (++splashShots % 12 == 0 && splashShots <= 60) shot(mc, "01-loading-" + splashShots);
                return;
            }
            if (mc.player == null || mc.world == null) return;
            if (STEPS.isEmpty()) plan(mc);
            if (--wait > 0) return;
            if (step < STEPS.size()) STEPS.get(step++).run();
        });
    }

    private static void plan(MinecraftClient mc) {
        wait = 160;
        then(20, () -> {
            if (BikiModClient.players != null) BikiModClient.players.debugWear(mc.player.getUuid(),
                    "bk-cape-nebula", "capes", "bk-hat-crown", "hats", "bk-wings-angel", "wings", "bk-aura-violet", "auras");
            BikiModClient.setHudEnabled(true);
            mc.player.setPitch(5f);
            mc.setScreen(null);
        });
        then(2, () -> { BikiModClient.config.speedShown = true; BikiModClient.config.biomeShown = true; BikiModClient.config.sessionShown = true;
            mc.player.getInventory().insertStack(new net.minecraft.item.ItemStack(net.minecraft.item.Items.ARROW, 32)); });
        then(10, () -> shot(mc, "02-hud"));
        then(20, () -> mc.setScreen(new BikiTitleScreen()));
        then(5, () -> shot(mc, "03-main-menu"));
        then(20, () -> mc.setScreen(new BikiHubScreen()));
        then(5, () -> shot(mc, "04-mod-menu"));
        then(5, () -> { if (mc.currentScreen instanceof BikiHubScreen hub) hub.debugOpen("Bicie"); });
        then(5, () -> shot(mc, "04-mod-options"));
        then(20, () -> mc.setScreen(new BikiWheelScreen()));
        then(5, () -> shot(mc, "05-wheel"));
        then(20, () -> mc.setScreen(new BikiEmotesScreen()));
        then(5, () -> shot(mc, "06-emotes"));
        then(30, () -> { mc.setScreen(null); mc.options.setPerspective(Perspective.THIRD_PERSON_BACK); });
        then(5, () -> shot(mc, "07-cosmetics-back"));
        for (String id : BikiCatalog.EMOTES.keySet()) {
            int at = id.equals("bk-breakdance") ? 64 : 34;
            then(at, () -> BikiEmote.start(mc, id));
            then(30, () -> shot(mc, "08-emote-" + id));
            then(140, () -> {});
        }
        then(20, () -> { mc.setScreen(null); mc.options.setPerspective(Perspective.FIRST_PERSON);
            var pos = mc.player.getPos(); var ahead = mc.player.getRotationVector().multiply(5);
            var server = mc.getServer(); server.execute(() -> server.getOverworld().spawnEntity(
                    new net.minecraft.entity.TntEntity(server.getOverworld(), pos.x + ahead.x, pos.y, pos.z + ahead.z, null))); });
        then(20, () -> shot(mc, "09-tnt"));
        then(10, () -> { for (int i = 0; i < 12; i++) BikiClientFeatures.nextStyle(BikiClientFeatures.BREAK);
            BikiModClient.config.theme = 0; BikiTheme.apply(); BikiModClient.config.crossShape = 2; BikiModClient.setCustomCrosshairEnabled(true);
            BikiModClient.config.noParticles = true; BikiModClient.config.hideFarItems = true; BikiModClient.config.hudSize = 3; });
        then(30, () -> { BikiFreeLook.set(mc, true); BikiFreeLook.turn(1000, 100); });
        then(6, () -> shot(mc, "10-freelook"));
        then(2, () -> { BikiFreeLook.set(mc, false); mc.setScreen(new BikiHubScreen()); });
        then(6, () -> { if (mc.currentScreen instanceof BikiHubScreen hub) hub.debugOpen("Niszczenie"); });
        then(6, () -> shot(mc, "11-sounds"));
        then(2, () -> { mc.setScreen(null); BikiModClient.applyPerformancePreset(BikiPerformance.Preset.POTATO); });
        then(40, () -> shot(mc, "12-potato"));
        // then(n, step) runs the step and only afterwards waits n ticks, so the pause goes on the setup step.
        then(30, () -> { BikiModClient.applyPerformancePreset(BikiPerformance.Preset.LOW); BikiModClient.setHudEnabled(true); BikiHuds.presetAll(); mc.player.setPitch(20f); });
        then(5, () -> shot(mc, "13-huds"));
        then(30, () -> { BikiHuds.presetPvp(); mc.setScreen(new BikiHudEditorScreen()); });
        then(5, () -> shot(mc, "14-editor"));
        then(20, () -> mc.setScreen(new BikiHubScreen()));
        then(5, () -> shot(mc, "15-menu"));
        then(40, () -> mc.setScreen(new net.minecraft.client.gui.screen.world.SelectWorldScreen(new BikiTitleScreen())));
        then(5, () -> shot(mc, "16-worlds"));
        then(40, () -> mc.setScreen(new net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen(new BikiTitleScreen())));
        then(5, () -> shot(mc, "17-servers"));
        then(40, () -> mc.setScreen(new net.minecraft.client.gui.screen.GameMenuScreen(true)));
        then(5, () -> shot(mc, "18-pause"));
        then(10, mc::scheduleStop);
    }
}
