package dev.ryanhcode.sable.mixin.clip_overwrite;

import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockReader;
import org.jetbrains.annotations.NotNull;

/**
 * 1.16.5 backport of the original {@code IBlockReader#clip} implementation and small helpers
 * used by {@link BlockGetterMixin}. Kept outside the interface mixin because Mixin 0.8.4 does
 * not reliably merge {@code @Unique static} methods declared on interface mixins.
 */
public final class ClipOverwriteHelper {

    private ClipOverwriteHelper() {
    }

    /**
     * Exact copy of vanilla 1.16.5 {@code IBlockReader#clip} (lambda$clip$0 / lambda$clip$1).
     */
    public static @NotNull BlockRayTraceResult originalClip(final IBlockReader level, final RayTraceContext clipContext) {
        return IBlockReader.<BlockRayTraceResult>traverseBlocks(clipContext.getFrom(), clipContext.getTo(), clipContext, (context, blockPos) -> {
            final BlockState blockState = level.getBlockState(blockPos);
            final FluidState fluidState = level.getFluidState(blockPos);
            final Vector3d from = context.getFrom();
            final Vector3d to = context.getTo();
            final VoxelShape blockShape = context.getBlockShape(blockState, level, blockPos);
            final BlockRayTraceResult blockResult = level.clipWithInteractionOverride(from, to, blockPos, blockShape, blockState);
            final VoxelShape fluidShape = context.getFluidShape(fluidState, level, blockPos);
            final BlockRayTraceResult fluidResult = fluidShape.clip(from, to, blockPos);
            final double blockDistance = blockResult == null ? Double.MAX_VALUE : context.getFrom().distanceToSqr(blockResult.getLocation());
            final double fluidDistance = fluidResult == null ? Double.MAX_VALUE : context.getFrom().distanceToSqr(fluidResult.getLocation());
            return blockDistance <= fluidDistance ? blockResult : fluidResult;
        }, context -> {
            final Vector3d diff = context.getFrom().subtract(context.getTo());
            return BlockRayTraceResult.miss(context.getTo(), Direction.getNearest(diff.x, diff.y, diff.z), new BlockPos(context.getTo()));
        });
    }

    /**
     * Rebuilds a RayTraceContext with different endpoints, preserving its block/fluid modes and
     * collision context when the context has been mixed into by {@link ClipContextMixin}.
     */
    public static RayTraceContext withEndpoints(final RayTraceContext context, final Vector3d from, final Vector3d to) {
        if (context instanceof ClipContextExtension) {
            return ((ClipContextExtension) context).sable$withEndpoints(from, to);
        }
        return new RayTraceContext(from, to, RayTraceContext.BlockMode.OUTLINE, RayTraceContext.FluidMode.NONE, (net.minecraft.entity.Entity) null);
    }

    /**
     * Vanilla miss result for a ray whose endpoints are equal, matching IBlockReader#clip's miss lambda.
     */
    public static BlockRayTraceResult missResult(final Vector3d from, final Vector3d to) {
        final Vector3d diff = from.subtract(to);
        return BlockRayTraceResult.miss(to, Direction.getNearest(diff.x, diff.y, diff.z), new BlockPos(to));
    }
}
