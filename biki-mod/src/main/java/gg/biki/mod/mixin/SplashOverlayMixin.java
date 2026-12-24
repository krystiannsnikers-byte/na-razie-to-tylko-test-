package gg.biki.mod.mixin;

import gg.biki.mod.BikiBackdrop;
import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers the Mojang loading screen with the BIKI one. */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void biki$splash(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        float done = reloadCompleteTime > -1L ? (Util.getMeasuringTimeMs() - reloadCompleteTime) / 1000f : -1f;
        float alpha = done < 1f ? 1f : Math.max(0f, 2f - done);
        if (alpha <= 0.02f) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        c.getMatrices().push();
        c.getMatrices().translate(0f, 0f, 200f);
        BikiBackdrop.draw(c, w, h, alpha);
        Ui.logo(c, w / 2, h / 2 - 34, 30, alpha);
        Ui.word(c, "BIKI LAUNCHER", w / 2 - Ui.wordWidth("BIKI LAUNCHER", 2) / 2, h / 2 + 6, 2, Ui.alpha(Ui.TEXT, alpha));
        int bar = Math.min(220, w - 40), x = (w - bar) / 2, y = h / 2 + 38;
        Ui.round(c, x, y, bar, 6, 3, Ui.alpha(0xFF2A2140, alpha));
        Ui.round(c, x, y, Math.max(6, (int) (bar * Math.min(1f, progress))), 6, 3, Ui.alpha(Ui.ACCENT, alpha));
        c.getMatrices().pop();
    }
}
