package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Weak PC mode: animated blocks (chests, signs, heads) further than 24 blocks are not drawn. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityDispatcherMixin {
    @Inject(method = "render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at = @At("HEAD"), cancellable = true)
    private void biki$skipFar(BlockEntity block, float delta, MatrixStack matrices, VertexConsumerProvider consumers, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        if (BikiModClient.config != null && BikiModClient.config.potato() && player != null
                && block.getPos().getSquaredDistance(player.getPos()) > 24 * 24) ci.cancel();
    }
}
