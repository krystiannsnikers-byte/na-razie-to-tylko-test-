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
    private final ModelPart cap, crown, gems, beanie, brim, pompom, feathers, tips, down;
    private final ModelPart letter, cloth, band, knot, gasFace, lenses, filter, devilFace, horns, devilEyes, ghostFace, ghostHoles, visor, visorFrame, halo, ears, earsInside;

    private static ModelPart build(ModelPartBuilder builder) {
        ModelData data = new ModelData();
        data.getRoot().addChild("p", builder, ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64).createModel();
    }

    private BikiCapFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
        cap = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.5f, -10.5f, -4.5f, 9f, 2.5f, 9f)
                .uv(0, 0).cuboid(-4f, -8.75f, -7.5f, 8f, 0.75f, 3f));
        // Crown: band with a rim, four tall corner points, four lower middle points and gems.
        ModelPartBuilder c = ModelPartBuilder.create().uv(0, 0).cuboid(-4.6f, -10f, -4.6f, 9.2f, 1.8f, 9.2f);
        for (float x : new float[]{-4.6f, 3.1f}) {
            for (float z : new float[]{-4.6f, 3.1f}) {
                c.uv(0, 0).cuboid(x, -11.6f, z, 1.5f, 1.6f, 1.5f).uv(0, 0).cuboid(x + 0.35f, -13f, z + 0.35f, 0.8f, 1.4f, 0.8f);
            }
        }
        c.uv(0, 0).cuboid(-1f, -11.4f, -4.6f, 2f, 1.4f, 0.8f).uv(0, 0).cuboid(-1f, -11.4f, 3.8f, 2f, 1.4f, 0.8f)
                .uv(0, 0).cuboid(-4.6f, -11.4f, -1f, 0.8f, 1.4f, 2f).uv(0, 0).cuboid(3.8f, -11.4f, -1f, 0.8f, 1.4f, 2f);
        crown = build(c);
        gems = build(ModelPartBuilder.create().uv(0, 0).cuboid(-0.8f, -9.9f, -5f, 1.6f, 1.6f, 0.5f)
                .uv(0, 0).cuboid(-3.4f, -9.6f, -4.9f, 1f, 1f, 0.4f).uv(0, 0).cuboid(2.4f, -9.6f, -4.9f, 1f, 1f, 0.4f));
        // Beanie: folded ribbed brim under a rounded top.
        ModelPartBuilder b = ModelPartBuilder.create().uv(0, 0).cuboid(-4.7f, -9.6f, -4.7f, 9.4f, 2f, 9.4f)
                .uv(0, 0).cuboid(-4.4f, -11.2f, -4.4f, 8.8f, 1.6f, 8.8f).uv(0, 0).cuboid(-3.6f, -12.4f, -3.6f, 7.2f, 1.2f, 7.2f)
                .uv(0, 0).cuboid(-2.2f, -13.2f, -2.2f, 4.4f, 0.8f, 4.4f);
        beanie = build(b);
        ModelPartBuilder ribs = ModelPartBuilder.create();
        for (float x = -4.2f; x < 4f; x += 2f) {
            ribs.uv(0, 0).cuboid(x, -9.5f, -5f, 1f, 1.8f, 0.3f).uv(0, 0).cuboid(x, -9.5f, 4.7f, 1f, 1.8f, 0.3f)
                    .uv(0, 0).cuboid(-5f, -9.5f, x, 0.3f, 1.8f, 1f).uv(0, 0).cuboid(4.7f, -9.5f, x, 0.3f, 1.8f, 1f);
        }
        brim = build(ribs);
        pompom = build(ModelPartBuilder.create().uv(0, 0).cuboid(-1.6f, -16f, -1.6f, 3.2f, 3.2f, 3.2f)
                .uv(0, 0).cuboid(-2.1f, -15.4f, -1.1f, 4.2f, 2f, 2.2f).uv(0, 0).cuboid(-1.1f, -15.4f, -2.1f, 2.2f, 2f, 4.2f));
        // One wing as a fan of single feathers growing towards +x; the other one is mirrored when drawn.
        feathers = fan(7, 6f, 16f, -44f, 12f, 2.4f, 0f);
        tips = fan(6, 5f, 12f, -34f, 13f, 2f, 0.5f);
        down = fan(4, 4f, 8f, -28f, 15f, 2.8f, 1f);
        letter = build(ModelPartBuilder.create().uv(0, 0).cuboid(-2.4f, -9.5f, -6.4f, 1.4f, 5f, 0.6f).uv(0, 0).cuboid(-1f, -5.9f, -6.4f, 2.6f, 1.4f, 0.6f));
        // The face is at z = -4; y runs from -8 (top of the head) to 0 (chin). Masks sit just in front of the hat layer.
        halo = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4f, -12.5f, -4f, 8f, 0.8f, 1.2f).uv(0, 0).cuboid(-4f, -12.5f, 2.8f, 8f, 0.8f, 1.2f)
                .uv(0, 0).cuboid(-4f, -12.5f, -2.8f, 1.2f, 0.8f, 5.6f).uv(0, 0).cuboid(2.8f, -12.5f, -2.8f, 1.2f, 0.8f, 5.6f));
        ears = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.6f, -11f, -1.5f, 3f, 2.6f, 1.4f).uv(0, 0).cuboid(-4.6f, -12f, -1.5f, 1.6f, 1f, 1.4f)
                .uv(0, 0).cuboid(1.6f, -11f, -1.5f, 3f, 2.6f, 1.4f).uv(0, 0).cuboid(3f, -12f, -1.5f, 1.6f, 1f, 1.4f));
        earsInside = build(ModelPartBuilder.create().uv(0, 0).cuboid(-3.8f, -10.4f, -1.8f, 1.6f, 1.6f, 0.4f).uv(0, 0).cuboid(2.2f, -10.4f, -1.8f, 1.6f, 1.6f, 0.4f));
        cloth = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.6f, -3.6f, -4.8f, 9.2f, 3.8f, 0.6f)
                .uv(0, 0).cuboid(-4.8f, -3.4f, -4.6f, 0.4f, 3.2f, 8f).uv(0, 0).cuboid(4.4f, -3.4f, -4.6f, 0.4f, 3.2f, 8f));
        band = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.75f, -7.2f, -4.85f, 9.5f, 1.4f, 9.7f));
        knot = build(ModelPartBuilder.create().uv(0, 0).cuboid(-1f, -7.3f, 4.8f, 2f, 1.6f, 0.8f).uv(0, 0).cuboid(-2f, -6f, 5f, 1f, 3.5f, 0.4f)
                .uv(0, 0).cuboid(1f, -6f, 5f, 1f, 2.8f, 0.4f));
        gasFace = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.3f, -6f, -4.8f, 8.6f, 6f, 0.6f));
        lenses = build(ModelPartBuilder.create().uv(0, 0).cuboid(-3.4f, -5.2f, -5.2f, 2.6f, 2.2f, 0.5f).uv(0, 0).cuboid(0.8f, -5.2f, -5.2f, 2.6f, 2.2f, 0.5f));
        filter = build(ModelPartBuilder.create().uv(0, 0).cuboid(-1.7f, -2.6f, -6.6f, 3.4f, 2.6f, 2f));
        devilFace = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.3f, -7f, -4.8f, 8.6f, 6.6f, 0.6f));
        horns = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.6f, -10f, -4.6f, 1.6f, 3f, 1.6f).uv(0, 0).cuboid(-5.2f, -11.6f, -4.6f, 1.1f, 1.8f, 1.1f)
                .uv(0, 0).cuboid(3f, -10f, -4.6f, 1.6f, 3f, 1.6f).uv(0, 0).cuboid(4.1f, -11.6f, -4.6f, 1.1f, 1.8f, 1.1f));
        devilEyes = build(ModelPartBuilder.create().uv(0, 0).cuboid(-3f, -5f, -5.1f, 2f, 1f, 0.4f).uv(0, 0).cuboid(1f, -5f, -5.1f, 2f, 1f, 0.4f)
                .uv(0, 0).cuboid(-2f, -2.4f, -5.1f, 4f, 0.8f, 0.4f));
        ghostFace = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.3f, -7.4f, -4.8f, 8.6f, 7.4f, 0.6f));
        ghostHoles = build(ModelPartBuilder.create().uv(0, 0).cuboid(-3f, -5.6f, -5.1f, 1.8f, 2.2f, 0.4f).uv(0, 0).cuboid(1.2f, -5.6f, -5.1f, 1.8f, 2.2f, 0.4f)
                .uv(0, 0).cuboid(-1.1f, -2.9f, -5.1f, 2.2f, 2.2f, 0.4f));
        visor = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4f, -5.6f, -5.1f, 8f, 2.2f, 0.4f));
        visorFrame = build(ModelPartBuilder.create().uv(0, 0).cuboid(-4.6f, -6.1f, -4.9f, 9.2f, 0.5f, 0.5f).uv(0, 0).cuboid(-4.6f, -3.4f, -4.9f, 9.2f, 0.5f, 0.5f)
                .uv(0, 0).cuboid(-4.8f, -5.4f, -4.7f, 0.4f, 1.6f, 9.2f).uv(0, 0).cuboid(4.4f, -5.4f, -4.7f, 0.4f, 1.6f, 9.2f));
    }

    /** Feathers leaving the root at growing angles; the longest ones are on top, like a real wing. */
    private static ModelPart fan(int count, float shortest, float longest, float first, float step, float width, float depth) {
        ModelData data = new ModelData();
        for (int i = 0; i < count; i++) {
            float length = longest - (longest - shortest) * (float) Math.pow(i / (double) (count - 1), 0.8);
            float angle = (float) Math.toRadians(first + i * step);
            data.getRoot().addChild("f" + i, ModelPartBuilder.create().uv(0, 0).cuboid(1f, -width / 2f, 0f, length, width, 0.6f),
                    ModelTransform.of(0f, i * 0.5f, depth + i * 0.06f, 0f, 0f, angle));
        }
        return TexturedModelData.of(data, 64, 64).createModel();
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
        boolean capEmote = emote != null && emote.id().equals("bow");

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
            if (hat.id().equals("bk-hat-crown")) {
                draw(crown, "gold_block", matrices, vertices, light);
                draw(gems, "amethyst_block", matrices, vertices, light);
            }
            else if (hat.id().equals("bk-hat-beanie")) {
                draw(beanie, "purple_wool", matrices, vertices, light);
                draw(brim, "magenta_wool", matrices, vertices, light);
                draw(pompom, "white_wool", matrices, vertices, light);
            } else if (hat.id().equals("santa-hat-pro")) {
                draw(beanie, "red_wool", matrices, vertices, light);
                draw(brim, "white_wool", matrices, vertices, light);
                draw(pompom, "white_wool", matrices, vertices, light);
            }
            matrices.pop();
        }

        if (emote != null && emote.id().equals("bk-takel")) {
            matrices.push();
            getContextModel().head.rotate(matrices);
            draw(letter, "lime_concrete", matrices, vertices, light);
            matrices.pop();
        }
        var self = net.minecraft.client.MinecraftClient.getInstance().player;
        String mask = BikiModClient.config == null || self == null || !self.getUuid().equals(player.getUuid()) ? "" : BikiModClient.config.mask;
        if (mask != null && !mask.isEmpty()) {
            matrices.push();
            getContextModel().head.rotate(matrices);
            switch (mask) {
                case "halo" -> draw(halo, "gold_block", matrices, vertices, light);
                case "cat" -> { draw(ears, "black_wool", matrices, vertices, light); draw(earsInside, "pink_wool", matrices, vertices, light); }
                case "ninja" -> { draw(cloth, "black_wool", matrices, vertices, light); draw(band, "red_wool", matrices, vertices, light); draw(knot, "red_wool", matrices, vertices, light); }
                case "gas" -> { draw(gasFace, "gray_concrete", matrices, vertices, light); draw(lenses, "lime_stained_glass", matrices, vertices, light); draw(filter, "iron_block", matrices, vertices, light); }
                case "devil" -> { draw(devilFace, "red_concrete", matrices, vertices, light); draw(horns, "blackstone", matrices, vertices, light); draw(devilEyes, "gold_block", matrices, vertices, light); }
                case "ghost" -> { draw(ghostFace, "white_concrete", matrices, vertices, light); draw(ghostHoles, "black_concrete", matrices, vertices, light); }
                case "neon" -> { draw(visor, "sea_lantern", matrices, vertices, light); draw(visorFrame, "black_concrete", matrices, vertices, light); }
                default -> { }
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
            draw(down, shadow ? "magenta_wool" : "snow", matrices, vertices, light);
            matrices.pop();
        }
    }
}
