package gg.biki.mod.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Writes a value past the slider's limits (fullbright). */
@Mixin(SimpleOption.class)
public interface SimpleOptionAccessor {
    @Accessor("value") void ziple$setValue(Object value);
}
