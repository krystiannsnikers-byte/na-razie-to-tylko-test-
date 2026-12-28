package gg.biki.mod.mixin;

import gg.biki.mod.BikiModClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.decoration.painting.PaintingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FPS: small things further than 24 blocks (drops, orbs, frames, stands, paintings) are not drawn. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void biki$skipFar(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (BikiModClient.config == null) return;
        // Weak PC mode also skips mobs and animals further than 32 blocks. Players are always drawn.
        if (BikiModClient.config.potato() && entity instanceof MobEntity && entity.squaredDistanceTo(x, y, z) > 32 * 32) { cir.setReturnValue(false); return; }
        if (!BikiModClient.config.hideFarItems && !BikiModClient.config.potato()) return;
        if ((entity instanceof ItemEntity || entity instanceof ExperienceOrbEntity || entity instanceof ItemFrameEntity
                || entity instanceof ArmorStandEntity || entity instanceof PaintingEntity)
                && entity.squaredDistanceTo(x, y, z) > 24 * 24) cir.setReturnValue(false);
    }
}
