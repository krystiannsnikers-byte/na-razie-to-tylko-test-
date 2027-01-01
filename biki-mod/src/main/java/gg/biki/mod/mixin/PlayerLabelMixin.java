package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hearts next to other players' nicks, only where the game shows the nick anyway. */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerLabelMixin {
    @ModifyVariable(method = "renderLabelIfPresent(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",
            at = @At("HEAD"), argsOnly = true)
    private Text ziple$hearts(Text name, AbstractClientPlayerEntity player) {
        if (BikiModClient.config == null || !BikiModClient.config.nickHearts || player == MinecraftClient.getInstance().player) return name;
        int hearts = (int) Math.ceil((player.getHealth() + player.getAbsorptionAmount()) / 2f);
        return name.copy().append(Text.literal(" " + hearts + "\u2764").formatted(Formatting.RED));
    }
}
