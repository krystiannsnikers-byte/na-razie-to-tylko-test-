package gg.biki.mod;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

/** Box around whatever the crosshair points at: a block, a whole bed, or a player or mob. */
final class BikiOutline {
    private static final int[] OUTLINE = {0, 0xFFFFFF, 0xFF3B3B, 0x35D6E8, 0xFFE04F, 0xFF6FC4, 0x101010};
    private static final String[] OUTLINE_NAMES = {"jak motyw", "biała", "czerwona", "turkusowa", "żółta", "różowa", "czarna"};
    static String colorName() { return OUTLINE_NAMES[Math.floorMod(BikiModClient.config.outlineColor, OUTLINE.length)]; }
    static void nextColor() { BikiModClient.config.outlineColor = (BikiModClient.config.outlineColor + 1) % OUTLINE.length; BikiModClient.config.save(); }
    private BikiOutline() {}

    static void register() { WorldRenderEvents.AFTER_ENTITIES.register(BikiOutline::draw); }

    private static Box target(MinecraftClient mc) {
        HitResult hit = mc.crosshairTarget;
        if (hit instanceof EntityHitResult e) return e.getEntity().isInvisible() ? null : e.getEntity().getBoundingBox();
        if (!(hit instanceof BlockHitResult block) || block.getType() == HitResult.Type.MISS) return null;
        BlockPos pos = block.getBlockPos();
        BlockState state = mc.world.getBlockState(pos);
        if (state.isAir()) return null;
        VoxelShape shape = state.getOutlineShape(mc.world, pos);
        if (shape.isEmpty()) return null;
        Box box = shape.getBoundingBox().offset(pos);
        if (state.getBlock() instanceof BedBlock) {
            Direction facing = state.get(HorizontalFacingBlock.FACING);
            BlockPos other = pos.offset(state.get(BedBlock.PART) == BedPart.FOOT ? facing : facing.getOpposite());
            BlockState half = mc.world.getBlockState(other);
            if (half.getBlock() instanceof BedBlock) box = box.union(half.getOutlineShape(mc.world, other).getBoundingBox().offset(other));
        }
        return box;
    }

    private static void draw(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (BikiModClient.config == null || !BikiModClient.config.blockOverlay || mc.world == null || mc.options.hudHidden
                || context.consumers() == null || context.matrixStack() == null) return;
        Box box = target(mc);
        if (box == null) return;
        Vec3d camera = context.camera().getPos();
        box = box.expand(0.004).offset(-camera.x, -camera.y, -camera.z);
        int chosen = Math.floorMod(BikiModClient.config.outlineColor, OUTLINE.length);
        int color = chosen == 0 ? BikiTheme.light() : OUTLINE[chosen];
        float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f, b = (color & 255) / 255f;
        MatrixStack matrices = context.matrixStack();
        WorldRenderer.renderFilledBox(matrices, context.consumers().getBuffer(RenderLayer.getDebugFilledBox()),
                box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, r, g, b, 0.22f);
        WorldRenderer.drawBox(matrices, context.consumers().getBuffer(RenderLayer.getLines()), box, r, g, b, 1f);
    }
}
