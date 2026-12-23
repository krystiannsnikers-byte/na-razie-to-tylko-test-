package gg.biki.mod.mixin;

import gg.biki.mod.BikiEmote;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whole-body moves: the moonwalk slide and the breakdance headspin. */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFFF)V", at = @At("TAIL"))
    private void biki$move(AbstractClientPlayerEntity player, MatrixStack matrices, float progress, float bodyYaw, float tickDelta, float scale, CallbackInfo ci) {
        BikiEmote.Playing emote = BikiEmote.get(player.getUuid());
        if (emote == null) return;
        float s = emote.strength(), t = emote.time() / 1000f;
        // The camera looks from the front, so lean and glide moves turn side-on to be visible.
        float side = switch (emote.id()) { case "biki-dance" -> 80f; case "bk-moonwalk" -> 90f; case "bow" -> 45f; default -> 0f; };
        if (side != 0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * s));
        if (emote.id().equals("bk-moonwalk") && BikiEmote.preview == null) {
            // Slides backwards, turns around and slides back to where it started.
            float half = emote.duration() / 2000f;
            float out = t < half ? t / half : 2f - t / half;
            if (t >= half) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f * Math.min(1f, (t - half) / 0.3f)));
            matrices.translate(0f, 0f, (t < half ? 1f : -1f) * out * 1.6f * s);
        } else if (emote.id().equals("bk-breakdance") && t >= 2.2f && t <= 4.6f) {
            float in = Math.min(1f, Math.min((t - 2.2f) / 0.35f, (4.6f - t) / 0.35f));
            matrices.translate(0f, 0.95f * in, 0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((t - 2.2f) * 620f));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180f * in));
            matrices.translate(0f, -0.95f * in, 0f);
        }
    }
}
