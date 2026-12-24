package gg.biki.mod.mixin;

import gg.biki.mod.BikiFreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the 360 camera is held, the mouse does not turn the player. */
@Mixin(Entity.class)
public abstract class EntityLookMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void biki$freeLook(double dx, double dy, CallbackInfo ci) {
        if (BikiFreeLook.active() && (Object) this == MinecraftClient.getInstance().player) {
            BikiFreeLook.turn(dx, dy);
            ci.cancel();
        }
    }
}
