package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FPS: no particles at all. */
@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {
    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void biki$noParticles(Particle particle, CallbackInfo ci) {
        if (BikiModClient.config != null && (BikiModClient.config.noParticles || BikiModClient.config.potato())) ci.cancel();
    }
}
