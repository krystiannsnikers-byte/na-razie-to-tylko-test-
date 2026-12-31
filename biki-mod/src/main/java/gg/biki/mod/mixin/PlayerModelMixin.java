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
        if (biki$posed) { m.rightLeg.pivotY = 12f; m.leftLeg.pivotY = 12f; m.rightLeg.pivotZ = 0f; m.leftLeg.pivotZ = 0f; m.head.pivotZ = 0f; m.body.pivotZ = 0f; m.head.roll = 0f; m.body.roll = 0f; m.body.yaw = 0f; biki$posed = false; }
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
            case "bk-moonwalk" -> {
                // One leg bends on its toes while the other glides back, then they swap.
                float cycle = (t * 1.25f) % 1f;
                boolean first = cycle < 0.5f;
                float k = (cycle % 0.5f) * 2f;
                ModelPart glide = first ? m.rightLeg : m.leftLeg, bend = first ? m.leftLeg : m.rightLeg;
                pose(glide, s, -0.55f + 1.25f * k, 0f, 0f);
                pose(bend, s, -0.75f + 0.2f * k, 0f, 0f);
                bend.pivotY = 12f - 1.6f * s;
                pose(m.rightArm, s, (first ? 0.55f : -0.55f) * (1f - 2f * k), 0f, 0.12f);
                pose(m.leftArm, s, (first ? -0.55f : 0.55f) * (1f - 2f * k), 0f, -0.12f);
                tip(m, 0.14f * s);
                m.head.pitch += 0.12f * s;
            }
            case "bk-breakdance" -> {
                float w = t * 8f;
                if (t < 2.2f || t > 4.6f) { // toprock: crossing arms and quick kicks
                    float sw = (float) Math.sin(w);
                    pose(m.rightArm, s, -1.3f, -0.7f * sw, 0.3f);
                    pose(m.leftArm, s, -1.3f, -0.7f * sw, -0.3f);
                    pose(m.rightLeg, s, -1.0f * Math.max(0f, sw), 0f, 0.15f);
                    pose(m.leftLeg, s, -1.0f * Math.max(0f, -sw), 0f, -0.15f);
                } else { // headspin: arms out, legs open in a split
                    float open = 0.85f + 0.3f * (float) Math.sin(t * 5f);
                    pose(m.rightArm, s, 0f, 0f, 2.7f);
                    pose(m.leftArm, s, 0f, 0f, -2.7f);
                    pose(m.rightLeg, s, 0.2f, 0f, open);
                    pose(m.leftLeg, s, -0.2f, 0f, -open);
                }
            }
            case "bk-takel" -> {
                // Hand with the L on the forehead, hopping from leg to leg with side kicks.
                float beat = (float) Math.sin(t * 9f);
                float hop = Math.abs(beat) * 1.6f * s;
                pose(m.rightArm, s, -2.35f, -0.65f, 0f);
                pose(m.leftArm, s, -0.3f, 0f, -0.9f - 0.3f * beat);
                pose(m.rightLeg, s, 0f, 0f, 0.95f * Math.max(0f, beat));
                pose(m.leftLeg, s, 0f, 0f, -0.95f * Math.max(0f, -beat));
                m.body.roll = 0.1f * beat * s; m.head.roll = -0.12f * beat * s;
                m.head.pivotY -= hop; m.body.pivotY -= hop; m.rightArm.pivotY -= hop; m.leftArm.pivotY -= hop;
                m.rightLeg.pivotY -= hop; m.leftLeg.pivotY -= hop;
            }
            case "bk-floss" -> {
                float swing = (float) Math.sin(t * 8f);
                float front = (float) Math.signum(Math.sin(t * 4f)) * 0.45f;
                pose(m.rightArm, s, front, 0f, 0.15f + 0.85f * swing);
                pose(m.leftArm, s, -front, 0f, -0.15f + 0.85f * swing);
                pose(m.rightLeg, s, 0f, 0f, -0.16f * swing);
                pose(m.leftLeg, s, 0f, 0f, -0.16f * swing);
                m.body.roll = -0.14f * swing * s; m.head.roll = 0.08f * swing * s;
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
