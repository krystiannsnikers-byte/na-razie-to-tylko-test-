package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossBarHud.class)
public abstract class BossBarMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void ziple$hide(DrawContext c, CallbackInfo ci) {
        if (BikiModClient.config != null && BikiModClient.config.hideBossbar) ci.cancel();
    }
}
