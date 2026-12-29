package gg.biki.mod.mixin;

import net.minecraft.client.gui.widget.ClickableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Older versions have no public setter for a button's height. */
@Mixin(ClickableWidget.class)
public interface ClickableHeight {
    @Mutable
    @Accessor("height")
    void biki$height(int height);
}
