package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import gg.biki.mod.PlayerCache;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps in the equipped BIKI cape texture. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
    private void biki$cape(CallbackInfoReturnable<SkinTextures> cir) {
        if (BikiModClient.players == null) return;
        AbstractClientPlayerEntity self = (AbstractClientPlayerEntity) (Object) this;
        PlayerCache.Item cape = BikiModClient.players.first(self.getUuid(), "capes");
        if (cape == null || gg.biki.mod.BikiEmote.hidesCape(self.getUuid()) || !(cape.id().equals("bk-cape-nebula") || cape.id().equals("bk-cape-sunset"))) return;
        Identifier texture = Identifier.of("biki_mod", "textures/cape/" + cape.id() + "_" + (System.currentTimeMillis() / 110 % 16) + ".png");
        SkinTextures s = cir.getReturnValue();
        cir.setReturnValue(new SkinTextures(s.texture(), s.textureUrl(), texture, s.elytraTexture(), s.model(), s.secure()));
    }
}
