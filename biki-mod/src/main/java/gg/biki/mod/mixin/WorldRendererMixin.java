package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "No rain": skips drawing the weather, which costs a lot of frames on weak computers. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true)
    private void biki$noRain(CallbackInfo ci) {
        if (BikiModClient.config != null && (BikiModClient.config.noRain || BikiModClient.config.potato())) ci.cancel();
    }
}
