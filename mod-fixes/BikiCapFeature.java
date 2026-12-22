package gg.biki.mod;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Draws BIKI hats and wings, plus the cap used by the bow and MJ emotes. */
public final class BikiCapFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private final ModelPart cap, crown, beanie, pompom, feathers, tips;

    private static ModelPart build(ModelPartBuilder builder) {
        ModelData data = new ModelData();
        data.getRoot().addChild("p", builder, ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64).createModel();
    }

    private BikiCapFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
        cap = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.5f, -10.5f, -4.5f, 9f, 2.5f, 9f)
                .uv(0, 0).cuboid(-4f, -8.75f, -7.5f, 8f, 0.75f, 3f));
        ModelPartBuilder c = ModelPartBuilder.create().uv(0, 0).cuboid(-4.5f, -10f, -4.5f, 9f, 2f, 9f);
        for (float x : new float[]{-4.5f, -1f, 2.5f}) {
            c.uv(0, 0).cuboid(x, -12.5f, -4.5f, 2f, 2.5f, 1f).uv(0, 0).cuboid(x, -12.5f, 3.5f, 2f, 2.5f, 1f);
        }
        crown = build(c);
        beanie = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.6f, -10.2f, -4.6f, 9.2f, 3f, 9.2f)
                .uv(0, 0).cuboid(-3.5f, -11.5f, -3.5f, 7f, 1.3f, 7f));
        pompom = build(ModelPartBuilder.create().uv(0, 0).cuboid(-1.5f, -14f, -1.5f, 3f, 2.5f, 3f));
        // One wing, growing towards +x from its root; the other one is mirrored when drawn.
        feathers = build(ModelPartBuilder.create()
                .uv(0, 0).cuboid(0f, -4f, 0f, 6f, 3f, 1f).uv(0, 0).cuboid(5f, -6f, 0f, 6f, 3f, 1f)
                .uv(0, 0).cuboid(10f, -7f, 0f, 5f, 3f, 1f).uv(0, 0).cuboid(1f, -1f, 0f, 5f, 4f, 0.8f)
                .uv(0, 0).cuboid(6f, -3f, 0f, 4f, 6f, 0.8f));
        tips = build(ModelPartBuilder.create().uv(0, 0).cuboid(3f, 3f, 0f, 2f, 3f, 0.7f)
                .uv(0, 0).cuboid(7f, 3f, 0f, 2f, 5f, 0.7f).uv(0, 0).cuboid(10f, -4f, 0f, 2f, 7f, 0.7f)
                .uv(0, 0).cuboid(13f, -4f, 0f, 2f, 4f, 0.7f));
    }

    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new BikiCapFeature(player));
        });
    }

    private static void draw(ModelPart part, String block, MatrixStack matrices, VertexConsumerProvider vertices, int light) {
        Identifier texture = Identifier.ofVanilla("textures/block/" + block + ".png");
        part.render(matrices, vertices.getBuffer(RenderLayer.getEntityCutoutNoCull(texture)), light, OverlayTexture.DEFAULT_UV);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertices, int light, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (player.isInvisible()) return;
        PlayerCache.Item hat = BikiModClient.players == null ? null : BikiModClient.players.first(player.getUuid(), "hats");
        PlayerCache.Item wings = BikiModClient.players == null ? null : BikiModClient.players.first(player.getUuid(), "wings");
        BikiEmote.Playing emote = BikiEmote.get(player.getUuid());
        boolean capEmote = emote != null && (emote.id().equals("bow") || emote.id().equals("biki-dance"));

        if (capEmote) {
            long t = emote.time();
            matrices.push();
            if (t > 700 && t < emote.duration() - 600) {
                getContextModel().rightArm.rotate(matrices);
                matrices.translate(-1f / 16f, 18.5f / 16f, 0f);
            } else {
                getContextModel().head.rotate(matrices);
            }
            draw(cap, "purple_wool", matrices, vertices, light);
            matrices.pop();
        } else if (hat != null) {
            matrices.push();
            getContextModel().head.rotate(matrices);
            if (hat.id().equals("bk-hat-crown")) draw(crown, "gold_block", matrices, vertices, light);
            else if (hat.id().equals("bk-hat-beanie")) {
                draw(beanie, "purple_wool", matrices, vertices, light);
                draw(pompom, "white_wool", matrices, vertices, light);
            } else if (hat.id().equals("santa-hat-pro")) {
                draw(beanie, "red_wool", matrices, vertices, light);
                draw(pompom, "white_wool", matrices, vertices, light);
            }
            matrices.pop();
        }

        if (wings == null) return;
        boolean shadow = wings.id().equals("bk-wings-shadow");
        boolean christmas = wings.id().equals("christmas-wings-pro");
        if (!shadow && !christmas && !wings.id().equals("bk-wings-angel")) return;
        float flap = 28f + (float) Math.sin((player.age + tickDelta) * (player.isOnGround() ? 0.09f : 0.35f)) * 14f;
        for (int side = -1; side <= 1; side += 2) {
            matrices.push();
            getContextModel().body.rotate(matrices);
            matrices.translate(side * 1f / 16f, 4f / 16f, 2.6f / 16f);
            matrices.scale(side, 1f, 1f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-flap));
            draw(feathers, shadow ? "black_wool" : christmas ? "red_wool" : "white_wool", matrices, vertices, light);
            draw(tips, shadow ? "purple_wool" : christmas ? "white_wool" : "light_blue_wool", matrices, vertices, light);
            matrices.pop();
        }
    }
}
