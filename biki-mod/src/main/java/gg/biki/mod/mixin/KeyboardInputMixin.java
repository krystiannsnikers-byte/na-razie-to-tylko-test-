package gg.biki.mod.mixin;

import gg.biki.mod.BikiFreeLook;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the 360 camera is on, the player can only walk forward: no strafing and no backing away. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void biki$forwardOnly(CallbackInfo ci) {
        if (!BikiFreeLook.active()) return;
        pressingLeft = false;
        pressingRight = false;
        pressingBack = false;
        movementSideways = 0f;
        movementForward = Math.max(0f, movementForward);
    }
}
