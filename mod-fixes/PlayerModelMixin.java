package gg.biki.mod.mixin;

import gg.biki.mod.BikiEmote;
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

/** Poses BIKI emotes on top of the vanilla animation. */
@Mixin(PlayerEntityModel.class)
public abstract class PlayerModelMixin {
    @Shadow @Final private ModelPart jacket;
    @Shadow @Final private ModelPart leftSleeve;
    @Shadow @Final private ModelPart rightSleeve;
    @Shadow @Final private ModelPart leftPants;
    @Shadow @Final private ModelPart rightPants;
    @Unique private boolean biki$posed;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void biki$animate(LivingEntity entity, float a, float b, float c, float d, float e, CallbackInfo ci) {
        PlayerEntityModel<?> m = (PlayerEntityModel<?>) (Object) this;
        // Vanilla does not reset these, so undo our own offsets before posing the next player.
        if (biki$posed) { m.head.pivotZ = 0f; m.body.pivotZ = 0f; m.head.roll = 0f; m.body.roll = 0f; m.body.yaw = 0f; biki$posed = false; }
        if (!(entity instanceof AbstractClientPlayerEntity player)) return;
        BikiEmote.Playing emote = BikiEmote.get(player.getUuid());
        if (emote == null) return;
        float s = emote.strength(), t = emote.time() / 1000f;
        switch (emote.id()) {
            case "biki-dance" -> {
                // Arms first, then the whole body tips forward around the ankles.
                pose(m.rightArm, s, 0.12f, 0f, 0.06f);
                pose(m.leftArm, s, 0.12f, 0f, -0.06f);
                if (emote.time() > 500 && emote.time() < emote.duration() - 700) m.rightArm.pitch = -1.3f * s;
                float hold = (float) (Math.sin(t * 2.2f) * 0.03f);
                tip(m, (0.62f + hold) * s);
            }
            case "bow" -> {
                pose(m.rightArm, s, emote.time() > 700 && emote.time() < emote.duration() - 600 ? -1.25f : -2.75f, 0f, 0f);
                pose(m.leftArm, s, 0.35f, 0f, -0.1f);
                float lean = 0.55f * s, dy = 12f - 12f * (float) Math.cos(lean), dz = -12f * (float) Math.sin(lean);
                m.body.pitch = lean; m.body.pivotY = dy; m.body.pivotZ = dz;
                m.head.pitch = lean * 0.6f; m.head.yaw = 0f; m.head.pivotY = dy; m.head.pivotZ = dz;
                m.rightArm.pivotY = 2f + dy; m.rightArm.pivotZ = dz;
                m.leftArm.pivotY = 2f + dy; m.leftArm.pivotZ = dz;
            }
            case "biki-walk" -> {
                float beat = t * 6.283f, sway = (float) Math.sin(beat);
                float bounce = Math.abs((float) Math.sin(beat)) * 1.2f * s;
                pose(m.rightArm, s, -1.4f + 0.9f * sway, 0f, 0.5f);
                pose(m.leftArm, s, -1.4f - 0.9f * sway, 0f, -0.5f);
                pose(m.rightLeg, s, -0.5f * Math.max(0f, sway), 0f, 0.12f + 0.15f * sway);
                pose(m.leftLeg, s, -0.5f * Math.max(0f, -sway), 0f, -0.12f + 0.15f * sway);
                m.body.yaw = 0.25f * sway * s; m.body.roll = 0.08f * sway * s;
                m.head.roll = -0.18f * sway * s;
                m.head.pivotY += bounce; m.body.pivotY += bounce; m.rightArm.pivotY += bounce; m.leftArm.pivotY += bounce;
            }
            case "bk-robot" -> {
                int step = (int) (t * 2.5f) % 4;
                pose(m.rightArm, s, step < 2 ? -1.57f : 0f, 0f, step == 1 ? 1.2f : 0.05f);
                pose(m.leftArm, s, step >= 2 ? -1.57f : 0f, 0f, step == 3 ? -1.2f : -0.05f);
                m.head.yaw = (step % 2 == 0 ? 0.6f : -0.6f) * s;
                m.body.yaw = (step < 2 ? 0.2f : -0.2f) * s;
                pose(m.rightLeg, s, step == 0 ? -0.5f : 0f, 0f, 0f);
                pose(m.leftLeg, s, step == 2 ? -0.5f : 0f, 0f, 0f);
            }
            default -> { return; }
        }
        biki$posed = true;
        m.hat.copyTransform(m.head); jacket.copyTransform(m.body); rightSleeve.copyTransform(m.rightArm); leftSleeve.copyTransform(m.leftArm); rightPants.copyTransform(m.rightLeg); leftPants.copyTransform(m.leftLeg);
    }

    /** Blends a limb from its vanilla rotation to the emote rotation. */
    @Unique
    private static void pose(ModelPart part, float s, float pitch, float yaw, float roll) {
        part.pitch += (pitch - part.pitch) * s;
        part.yaw += (yaw - part.yaw) * s;
        part.roll += (roll - part.roll) * s;
    }

    /** Rotates the whole figure forward around its feet. */
    @Unique
    private static void tip(PlayerEntityModel<?> m, float angle) {
        for (ModelPart part : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
            float height = 24f - part.pivotY;
            part.pivotY = 24f - height * (float) Math.cos(angle);
            part.pivotZ = -height * (float) Math.sin(angle);
            part.pitch += angle;
        }
    }
}
