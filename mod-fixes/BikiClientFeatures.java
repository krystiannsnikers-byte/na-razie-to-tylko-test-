package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;

/** Optional local feedback sounds and client-side hitbox switch. */
public final class BikiClientFeatures {
    public static boolean keyboardSounds = true;
    public static boolean mouseSounds = true;
    public static boolean hitSounds = true;
    public static boolean placeSounds = true;
    public static boolean hitboxes = false;
    private static boolean w,a,s,d,jump,sprint,attack,use;
    private static boolean hitboxesApplied;
    private static boolean appliedHitboxes;
    private BikiClientFeatures() {}

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            w=a=s=d=jump=sprint=attack=use=false;
            return;
        }
        boolean nw=mc.options.forwardKey.isPressed(), na=mc.options.leftKey.isPressed();
        boolean ns=mc.options.backKey.isPressed(), nd=mc.options.rightKey.isPressed();
        boolean nj=mc.options.jumpKey.isPressed(), nr=mc.options.sprintKey.isPressed();
        boolean nl=mc.options.attackKey.isPressed(), nu=mc.options.useKey.isPressed();
        if (keyboardSounds && (nw&&!w || na&&!a || ns&&!s || nd&&!d || nj&&!jump || nr&&!sprint))
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.16f, 1.55f);
        if (mouseSounds && nl&&!attack) {
            if (hitSounds) mc.player.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_STRONG.value(), 0.22f, 1.25f);
            else mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.16f, 1.0f);
        }
        if (mouseSounds && nu&&!use) {
            if (placeSounds && mc.crosshairTarget instanceof BlockHitResult
                    && mc.player.getMainHandStack().getItem() instanceof BlockItem) {
                mc.player.playSound(SoundEvents.BLOCK_STONE_PLACE.value(), 0.22f, 1.35f);
            } else mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.14f, 1.35f);
        }
        w=nw; a=na; s=ns; d=nd; jump=nj; sprint=nr; attack=nl; use=nu;
        if (!hitboxesApplied || appliedHitboxes != hitboxes) {
            mc.getEntityRenderDispatcher().setRenderHitboxes(hitboxes);
            appliedHitboxes = hitboxes;
            hitboxesApplied = true;
        }
    }

    public static void click(MinecraftClient mc) {
        if (mc != null && mc.player != null && mouseSounds)
            mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.18f, 1.15f);
    }
}
