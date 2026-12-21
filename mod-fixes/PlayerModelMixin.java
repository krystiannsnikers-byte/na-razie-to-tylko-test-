package gg.biki.mod.mixin;

import gg.biki.mod.AnimationManager;
import gg.biki.mod.BikiEmote;
import gg.biki.mod.BikiModClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies BIKI animations and the local emote on top of the vanilla pose. */
@Mixin(PlayerEntityModel.class)
public abstract class PlayerModelMixin {
    @Shadow @Final private ModelPart jacket;
    @Shadow @Final private ModelPart leftSleeve;
    @Shadow @Final private ModelPart rightSleeve;
    @Shadow @Final private ModelPart leftPants;
    @Shadow @Final private ModelPart rightPants;
    @Unique private boolean biki$leaned;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void biki$animate(LivingEntity entity, float a, float b, float c, float d, float e, CallbackInfo ci) {
        PlayerEntityModel<?> m = (PlayerEntityModel<?>) (Object) this;
        // Vanilla never resets these two, so undo our own lean before posing anything else.
        if (biki$leaned) { m.head.pivotZ = 0f; m.body.pivotZ = 0f; biki$leaned = false; }
        if (!(entity instanceof AbstractClientPlayerEntity p)) return;
        boolean changed = false;
        if (BikiModClient.online()) {
            AnimationManager.Active act = BikiModClient.animations.get(p.getUuid());
            if (act != null) {
                set(m.head, act, "head"); set(m.body, act, "body"); set(m.rightArm, act, "rightArm"); set(m.leftArm, act, "leftArm"); set(m.rightLeg, act, "rightLeg"); set(m.leftLeg, act, "leftLeg");
                changed = true;
            }
        }
        if (p == MinecraftClient.getInstance().player && BikiEmote.active()) {
            float s = BikiEmote.strength();
            float lean = 0.55f * s;
            float dy = 12f - 12f * (float) Math.cos(lean), dz = -12f * (float) Math.sin(lean);
            m.body.pitch = lean; m.body.pivotY = dy; m.body.pivotZ = dz;
            m.head.pitch = lean * 0.6f; m.head.yaw = 0f; m.head.pivotY = dy; m.head.pivotZ = dz;
            m.rightArm.pivotY = 2f + dy; m.rightArm.pivotZ = dz;
            m.leftArm.pivotY = 2f + dy; m.leftArm.pivotZ = dz;
            float armTarget = BikiEmote.capInHand() ? -1.25f : -2.75f;
            m.rightArm.pitch = m.rightArm.pitch * (1f - s) + armTarget * s;
            m.rightArm.yaw *= 1f - s;
            m.leftArm.pitch = m.leftArm.pitch * (1f - s) + 0.35f * s;
            biki$leaned = true;
            changed = true;
        }
        if (!changed) return;
        m.hat.copyTransform(m.head); jacket.copyTransform(m.body); rightSleeve.copyTransform(m.rightArm); leftSleeve.copyTransform(m.leftArm); rightPants.copyTransform(m.rightLeg); leftPants.copyTransform(m.leftLeg);
    }
    @Unique
    private static void set(ModelPart part, AnimationManager.Active act, String bone) {
        float[] r = act.anim().sample(bone, act.t());
        if (r != null) { part.pitch = r[0]; part.yaw = r[1]; part.roll = r[2]; }
    }
}
