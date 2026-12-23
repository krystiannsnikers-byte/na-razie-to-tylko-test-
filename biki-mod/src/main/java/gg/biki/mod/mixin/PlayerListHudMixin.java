package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import gg.biki.mod.PlayerCache;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BIKI logo next to the nick on the TAB list. */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
    private void biki$tabLogo(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        if (!BikiModClient.showLogo || BikiModClient.players == null) return;
        PlayerCache.Badge badge = BikiModClient.players.badge(entry.getProfile().getId());
        if (badge == null) return;
        Text logo = Text.literal(badge.owner() ? "\uE001" : "\uE000").setStyle(Style.EMPTY.withFont(Identifier.of("biki_mod", "icons")));
        cir.setReturnValue(Text.empty().append(logo).append(" ").append(cir.getReturnValue()));
    }
}
