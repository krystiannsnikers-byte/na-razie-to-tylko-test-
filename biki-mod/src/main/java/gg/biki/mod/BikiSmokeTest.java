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

    /** Puts a bed or a block just ahead of the player and aims at it. */
    private static void look(MinecraftClient mc, net.minecraft.block.Block block) {
        var server = mc.getServer();
        var feet = mc.player.getBlockPos();
        server.execute(() -> {
            var world = server.getOverworld();
            var front = feet.south(2);
            world.setBlockState(front.south(), net.minecraft.block.Blocks.AIR.getDefaultState(), 18);
            var state = block.getDefaultState();
            if (block instanceof net.minecraft.block.BedBlock) {
                var bed = state.with(net.minecraft.block.HorizontalFacingBlock.FACING, net.minecraft.util.math.Direction.SOUTH);
                world.setBlockState(front, bed.with(net.minecraft.block.BedBlock.PART, net.minecraft.block.enums.BedPart.FOOT), 18);
                world.setBlockState(front.south(), bed.with(net.minecraft.block.BedBlock.PART, net.minecraft.block.enums.BedPart.HEAD), 18);
            } else world.setBlockState(front, state, 18);
            var player = server.getPlayerManager().getPlayer(mc.player.getUuid());
            if (player != null) player.teleport(world, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0f, 36f);
        });
    }

    private static java.util.List<BikiConfig.Worn> worn(String... idAndCategory) {
        var list = new ArrayList<BikiConfig.Worn>();
        for (int i = 0; i + 1 < idAndCategory.length; i += 2) {
            var w = new BikiConfig.Worn(); w.id = idAndCategory[i]; w.category = idAndCategory[i + 1]; list.add(w);
        }
        return list;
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
        // With the 360 camera on, holding "left" must not move the player sideways.
        then(5, () -> mc.options.leftKey.setPressed(true));
        then(5, () -> { System.out.println("WALK_360 sideways " + mc.player.input.movementSideways); BikiFreeLook.set(mc, false); });
        then(2, () -> { System.out.println("WALK_NORMAL sideways " + mc.player.input.movementSideways); mc.options.leftKey.setPressed(false); });
        then(2, () -> mc.setScreen(new BikiHubScreen()));
        then(6, () -> { if (mc.currentScreen instanceof BikiHubScreen hub) hub.debugOpen("Niszczenie"); });
        then(6, () -> shot(mc, "11-sounds"));
        then(2, () -> { mc.setScreen(null); BikiModClient.applyPerformancePreset(BikiPerformance.Preset.POTATO); });
        then(40, () -> shot(mc, "12-potato"));
        // then(n, step) runs the step and only afterwards waits n ticks, so the pause goes on the setup step.
        then(30, () -> { BikiModClient.applyPerformancePreset(BikiPerformance.Preset.LOW); BikiModClient.setHudEnabled(true); BikiHuds.presetAll(); mc.player.setPitch(20f); });
        then(5, () -> shot(mc, "13-huds"));
        then(10, () -> { BikiHuds.presetPvp(); var server = mc.getServer(); var id = mc.player.getUuid(); server.execute(() -> {
            var p = server.getPlayerManager().getPlayer(id);
            p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.SPEED, 1800, 1));
            p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.STRENGTH, 160, 0));
            p.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, new net.minecraft.item.ItemStack(net.minecraft.item.Items.DIAMOND_HELMET));
            p.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new net.minecraft.item.ItemStack(net.minecraft.item.Items.IRON_CHESTPLATE));
            p.getInventory().setStack(9, new net.minecraft.item.ItemStack(net.minecraft.item.Items.GOLDEN_APPLE, 12));
            p.getInventory().setStack(20, new net.minecraft.item.ItemStack(net.minecraft.item.Items.ENDER_PEARL, 16));
        }); });
        then(30, () -> {});
        then(5, () -> shot(mc, "13b-effects-eq"));
        then(100, () -> { BikiHud.batched = false; BikiHud.spent = 0; BikiHud.frames = 0; });
        then(5, () -> { System.out.println("HUD_MS unbatched " + (BikiHud.spent / 1e6 / Math.max(1, BikiHud.frames)) + " frames " + BikiHud.frames);
            BikiHud.batched = true; BikiHud.spent = 0; BikiHud.frames = 0; });
        then(100, () -> {});
        then(5, () -> System.out.println("HUD_MS batched " + (BikiHud.spent / 1e6 / Math.max(1, BikiHud.frames)) + " frames " + BikiHud.frames));
        then(5, () -> { if (BikiModClient.players != null) BikiModClient.players.debugWear(mc.player.getUuid()); BikiModClient.config.worn = worn("bk-cape-sunset", "capes", "bk-hat-beanie", "hats", "bk-mask-ninja", "accessories"); mc.options.setPerspective(net.minecraft.client.option.Perspective.THIRD_PERSON_FRONT); BikiEmote.start(mc, "bk-takel"); });
        then(25, () -> {});
        then(5, () -> shot(mc, "13c-takel-mask"));
        then(5, () -> { BikiEmote.start(mc, "bk-floss"); BikiModClient.config.worn = worn("bk-mask-devil", "accessories", "bk-wings-shadow", "wings"); });
        then(25, () -> {});
        then(5, () -> shot(mc, "13d-floss-mask"));
        then(5, () -> { BikiModClient.config.worn = null; mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON); });
        then(30, () -> { BikiHuds.presetPvp(); mc.setScreen(new BikiHudEditorScreen()); });
        then(5, () -> shot(mc, "14-editor"));
        then(20, () -> { BikiHud.setSize("inv", 1.4f); BikiHud.setSize("eq", 1.4f); BikiHud.setSize("keys", 0.7f); });
        then(5, () -> shot(mc, "14b-resized"));
        then(5, () -> { BikiHud.setSize("inv", 1f); BikiHud.setSize("eq", 1f); BikiHud.setSize("keys", 1f); });
        then(20, () -> mc.setScreen(new BikiHubScreen()));
        then(5, () -> { if (mc.currentScreen instanceof BikiHubScreen hub) hub.debugOpen("Zoom"); });
        then(5, () -> shot(mc, "14c-zoom-key"));
        then(20, () -> mc.setScreen(new BikiHubScreen()));
        then(5, () -> shot(mc, "15-menu"));
        then(5, () -> { if (mc.currentScreen instanceof BikiHubScreen hub) hub.debugOpen("Waypointy"); });
        then(5, () -> shot(mc, "15b-menu-chosen"));
        then(5, () -> mc.setScreen(new BikiSongScreen()));
        then(5, () -> shot(mc, "15e-song"));
        then(5, () -> { mc.setScreen(new BikiHubScreen()); BikiHubScreen.spent = 0; BikiHubScreen.frames = 0; });
        then(100, () -> {});
        then(5, () -> { System.out.println("HUB_MS " + (BikiHubScreen.spent / 1e6 / Math.max(1, BikiHubScreen.frames)));
            BikiModClient.config.lowHpPulse = true; BikiModClient.config.trail = 1; });
        then(5, () -> { BikiExtras.removeAll(); BikiExtras.addPoint(); BikiModClient.config.itemPhysics = true; BikiModClient.config.fullbright = true; BikiModClient.config.timeMode = 3; BikiExtras.nextHitColor();
            mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON);
            mc.setScreen(null); mc.player.setYaw(0f); mc.player.setPitch(30f);
            var server = mc.getServer(); var id = mc.player.getUuid(); server.execute(() -> {
                var p = server.getPlayerManager().getPlayer(id);
                for (var item : new net.minecraft.item.Item[]{net.minecraft.item.Items.DIAMOND_SWORD, net.minecraft.item.Items.APPLE, net.minecraft.item.Items.BRICKS}) {
                    var drop = new net.minecraft.entity.ItemEntity(server.getOverworld(), p.getX() + (item == net.minecraft.item.Items.APPLE ? 0 : item == net.minecraft.item.Items.BRICKS ? 1 : -1), p.getY() + 0.5, p.getZ() + 2.5, new net.minecraft.item.ItemStack(item));
                    drop.setPickupDelay(2000); drop.setVelocity(0, 0, 0); server.getOverworld().spawnEntity(drop);
                }
                server.getCommandManager().executeWithPrefix(server.getCommandSource(), "say test");
                server.getCommandManager().executeWithPrefix(server.getCommandSource(), "say test");
                server.getCommandManager().executeWithPrefix(server.getCommandSource(), "scoreboard objectives add z dummy \"Ziple\"");
                server.getCommandManager().executeWithPrefix(server.getCommandSource(), "scoreboard objectives setdisplay sidebar z");
                server.getCommandManager().executeWithPrefix(server.getCommandSource(), "scoreboard players set ktos z 5");
                p.teleport(server.getOverworld(), p.getX(), p.getY(), p.getZ() - 2, 0f, 32f);
            }); BikiModClient.config.scoreboard = 1; });
        then(40, () -> {});
        then(20, () -> mc.options.setPerspective(net.minecraft.client.option.Perspective.FIRST_PERSON));
        then(5, () -> shot(mc, "15c-world"));
        then(5, () -> mc.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(mc.player)));
        then(5, () -> shot(mc, "15d-inventory"));
        then(5, () -> { mc.setScreen(null); BikiModClient.config.fullbright = false; BikiModClient.config.timeMode = 0; BikiModClient.config.scoreboard = 0; BikiExtras.removeAll(); });
        then(40, () -> mc.setScreen(new net.minecraft.client.gui.screen.world.SelectWorldScreen(new BikiTitleScreen())));
        then(5, () -> shot(mc, "16-worlds"));
        then(40, () -> mc.setScreen(new net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen(new BikiTitleScreen())));
        then(5, () -> shot(mc, "17-servers"));
        then(40, () -> mc.setScreen(new net.minecraft.client.gui.screen.GameMenuScreen(true)));
        then(5, () -> shot(mc, "18-pause"));
        then(20, () -> { mc.setScreen(null); BikiModClient.setHudEnabled(true); BikiHuds.preset(); look(mc, net.minecraft.block.Blocks.RED_BED); });
        then(5, () -> shot(mc, "19-bed"));
        then(20, () -> look(mc, net.minecraft.block.Blocks.STONE));
        then(5, () -> shot(mc, "20-block"));
        then(10, () -> { for (int i = 0; i < 24; i++) { BikiClientFeatures.nextStyle(BikiClientFeatures.HIT); } });
        then(10, mc::scheduleStop);
    }
}
