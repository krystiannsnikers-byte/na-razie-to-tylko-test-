package gg.biki.mod;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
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

/** The purple cap that appears while the emote plays. */
public final class BikiCapFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/block/purple_wool.png");
    private final ModelPart cap;

    private BikiCapFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
        ModelData data = new ModelData();
        data.getRoot().addChild("cap", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.5f, -10.5f, -4.5f, 9f, 2.5f, 9f)
                .uv(0, 0).cuboid(-4f, -8.75f, -7.5f, 8f, 0.75f, 3f), ModelTransform.NONE);
        cap = TexturedModelData.of(data, 64, 32).createModel();
    }

    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new BikiCapFeature(player));
        });
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertices, int light, AbstractClientPlayerEntity player,
                       float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (player != MinecraftClient.getInstance().player || player.isInvisible() || !BikiEmote.active()) return;
        matrices.push();
        if (BikiEmote.capInHand()) {
            getContextModel().rightArm.rotate(matrices);
            matrices.translate(-1f / 16f, 18.5f / 16f, 0f);
        } else {
            getContextModel().head.rotate(matrices);
        }
        cap.render(matrices, vertices.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE)), light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }
}
