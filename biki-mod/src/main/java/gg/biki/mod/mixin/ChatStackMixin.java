package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The same message again and again becomes one line with "(x3)". */
@Mixin(ChatHud.class)
public abstract class ChatStackMixin {
    @Unique private String ziple$last = "";
    @Unique private Text ziple$shown;
    @Unique private int ziple$count;

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true)
    private Text ziple$stack(Text message, Text same, MessageSignatureData signature, MessageIndicator indicator) {
        if (BikiModClient.config == null || !BikiModClient.config.chatStack) return message;
        String text = message.getString();
        var messages = ((ChatHudAccessor) this).ziple$messages();
        boolean repeat = !text.isBlank() && text.equals(ziple$last) && !messages.isEmpty() && messages.get(0).content() == ziple$shown;
        ziple$last = text;
        ziple$count = repeat ? ziple$count + 1 : 1;
        Text result = message;
        if (repeat) {
            messages.remove(0);
            ((ChatHudAccessor) this).ziple$refresh();
            result = message.copy().append(Text.literal(" (x" + ziple$count + ")").styled(s -> s.withColor(0x7CFFA8)));
        }
        ziple$shown = result;
        return result;
    }
}
