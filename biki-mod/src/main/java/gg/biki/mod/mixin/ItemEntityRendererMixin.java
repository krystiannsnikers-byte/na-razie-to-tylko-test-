package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Item physics": dropped things lie still on the ground instead of floating and spinning. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    @Inject(method = "render(Lnet/minecraft/entity/ItemEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"), cancellable = true)
    private void ziple$lie(ItemEntity item, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        if (BikiModClient.config == null || !BikiModClient.config.itemPhysics) return;
        var stack = item.getStack();
        boolean block = stack.getItem() instanceof BlockItem;
        matrices.push();
        matrices.translate(0f, block ? 0f : 0.02f + (item.getId() % 16) * 0.001f, 0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((item.getId() * 47) % 360));
        if (!block) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
        MinecraftClient.getInstance().getItemRenderer().renderItem(stack, ModelTransformationMode.GROUND, light, OverlayTexture.DEFAULT_UV,
                matrices, vertices, item.getWorld(), item.getId());
        matrices.pop();
        ci.cancel();
    }
}
