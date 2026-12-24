package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Low fire": moves the burning overlay down so it does not cover the fight. */
@Mixin(InGameOverlayRenderer.class)
public abstract class InGameOverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void biki$lowFireStart(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        matrices.push();
        if (BikiModClient.config != null && BikiModClient.config.lowFire) matrices.translate(0f, -0.28f, 0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void biki$lowFireEnd(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        matrices.pop();
    }
}
