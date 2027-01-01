package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The box on the right: normal, smaller or hidden. */
@Mixin(InGameHud.class)
public abstract class ScoreboardMixin {
    private static final String SIDEBAR = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V";

    @Inject(method = SIDEBAR, at = @At("HEAD"), cancellable = true)
    private void ziple$start(DrawContext c, ScoreboardObjective objective, CallbackInfo ci) {
        int mode = BikiModClient.config == null ? 0 : BikiModClient.config.scoreboard;
        if (mode == 2) { ci.cancel(); return; }
        gg.biki.mod.BikiHud.sidebarSeen = System.currentTimeMillis();
        c.getMatrices().push();
        if (mode == 1) { // shrink towards the middle of the right edge
            float x = c.getScaledWindowWidth(), y = c.getScaledWindowHeight() / 2f;
            c.getMatrices().translate(x * 0.25f, y * 0.25f, 0f);
            c.getMatrices().scale(0.75f, 0.75f, 1f);
        }
    }

    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
    private void ziple$effects(CallbackInfo ci) {
        var cfg = BikiModClient.config;
        if (cfg != null && BikiModClient.hudEnabled && cfg.effectsShown) ci.cancel();
    }

    @Inject(method = SIDEBAR, at = @At("RETURN"))
    private void ziple$end(DrawContext c, ScoreboardObjective objective, CallbackInfo ci) {
        if (BikiModClient.config == null || BikiModClient.config.scoreboard != 2) c.getMatrices().pop();
    }
}
