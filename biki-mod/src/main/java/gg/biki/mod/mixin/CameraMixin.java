package gg.biki.mod.mixin;

import gg.biki.mod.BikiFreeLook;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 360 camera: the camera takes its own angle instead of the player's. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V", ordinal = 0))
    private void biki$freeLook(Camera camera, float yaw, float pitch) {
        if (BikiFreeLook.active()) setRotation(BikiFreeLook.yaw(), BikiFreeLook.pitch());
        else setRotation(yaw, pitch);
    }
}
