package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import gg.biki.mod.PlayerCache;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shows the BIKI mark next to the local BIKI user's name even before API badge sync. */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void biki$logo(CallbackInfoReturnable<Text> cir) {
        if (!BikiModClient.showLogo || BikiModClient.config == null) return;

        PlayerEntity player = (PlayerEntity) (Object) this;
        boolean localBikiUser = player.getUuid().equals(BikiModClient.self());
        PlayerCache.Badge badge = BikiModClient.players == null
                ? null
                : BikiModClient.players.badge(player.getUuid());

        // The local user's logo must not depend on a successful network/API lookup.
        if (!localBikiUser && badge == null) return;

        boolean owner = badge != null && badge.owner();
        String glyph = owner ? "\\uE001" : "\\uE000";
        Text logo = Text.literal(glyph)
                .setStyle(Style.EMPTY.withFont(Identifier.of("biki_mod", "icons")));
        cir.setReturnValue(Text.empty().append(logo).append(" ").append(cir.getReturnValue()));
    }
}
