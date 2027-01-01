package gg.biki.mod.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shows your own name tag (with the BIKI logo) in third person. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void biki$ownLabel(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (entity == mc.player && (gg.biki.mod.BikiModClient.config == null || gg.biki.mod.BikiModClient.config.ownNick) && gg.biki.mod.BikiEmote.preview == null && !mc.options.hudHidden && !mc.options.getPerspective().isFirstPerson()) cir.setReturnValue(true);
    }
}
