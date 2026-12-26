package dev.ryanhcode.sable.mixin.clip_overwrite;

import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.IBlockReader;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Predicate;

/**
 * Overwrites raycasts to take sublevels into account
 *
 * TODO: The priority is currently higher simply to take priority over lithium, but usage of Lithium's raycast replacement alongside our sub-level stuff would be far nicer.
 */
@Mixin(value = IBlockReader.class, priority = 1100)
public interface BlockGetterMixin {

    @Shadow
    BlockState getBlockState(BlockPos blockPos);

    /**
     * @author RyanH
     * @reason Overwrites raycasts to take sublevels into account
     */
    @Overwrite
    default BlockRayTraceResult rayTraceBlocks(RayTraceContext clipContext) {
        final IBlockReader self = (IBlockReader) this;

        if (!(this instanceof World) || (clipContext instanceof ClipContextExtension && ((ClipContextExtension) clipContext).sable$doNotProject())) {
            final World level = (World) this;
            // If the level cannot have sublevels, use the original method
            return originalClip(self, clipContext);
        }

        final SubLevel ignoredSubLevel = clipContext instanceof ClipContextExtension ?
                ((ClipContextExtension) clipContext).sable$getIgnoredSubLevel() : null;

        final Predicate<SubLevel> subLevelIgnoring = clipContext instanceof ClipContextExtension ?
                ((ClipContextExtension) clipContext).sable$getSubLevelIgnoring() : null;

        final ActiveSableCompanion helper = Sable.HELPER;

        // if the context is already within a sub-level, project outward
        final SubLevel fromSubLevel = helper.getContaining(level, clipContext.getFrom());
        if (fromSubLevel != null) {
            Pose3dc pose = fromSubLevel.logicalPose();

            if (level instanceof LevelPoseProviderExtension) {
                final LevelPoseProviderExtension extension = (LevelPoseProviderExtension) level;
                pose = extension.sable$getPose(fromSubLevel);
            }

            final Vector3dc from = pose.transformPosition(JOMLConversion.toJOML(clipContext.getFrom()));
            clipContext = new RayTraceContext(JOMLConversion.toMojang(from), clipContext.getTo(), clipContext.block, clipContext.fluid, clipContext.collisionContext);
        }

        final SubLevel toSubLevel = helper.getContaining(level, clipContext.getTo());
        if (toSubLevel != null) {
            Pose3dc pose = toSubLevel.logicalPose();

            if (level instanceof LevelPoseProviderExtension) {
                final LevelPoseProviderExtension extension = (LevelPoseProviderExtension) level;
                pose = extension.sable$getPose(toSubLevel);
            }

            final Vector3dc to = pose.transformPosition(JOMLConversion.toJOML(clipContext.getTo()));
            clipContext = new RayTraceContext(clipContext.getFrom(), JOMLConversion.toMojang(to), clipContext.block, clipContext.fluid, clipContext.collisionContext);
        }

        BlockRayTraceResult minResult;
        double minDistance = Double.MAX_VALUE;

        if (clipContext instanceof ClipContextExtension && ((ClipContextExtension) clipContext).sable$isIgnoreMainLevel()) {
            final Vector3d diff = clipContext.getFrom().subtract(clipContext.getTo());
            minResult = new BlockRayTraceResult(clipContext.getTo(), Direction.getFacingFromVector(diff.x, diff.y, diff.z), new BlockPos(clipContext.getTo()), false);
        } else {
            minResult = originalClip(self, clipContext);
            minDistance = minResult.getLocation().distanceTo(clipContext.getFrom());
        }


        final BoundingBox3d bounds = new BoundingBox3d(clipContext.getFrom(), clipContext.getTo());
        final Iterable<SubLevel> subLevels = helper.getAllIntersecting(level, bounds);

        for (final SubLevel subLevel : subLevels) {
            if (subLevel == ignoredSubLevel || (subLevelIgnoring != null && subLevelIgnoring.test(subLevel))) {
                continue; // skip the data we are ignoring
            }

            // Do the raycast within the data
            Pose3dc pose = subLevel.logicalPose();

            if (level instanceof LevelPoseProviderExtension) {
                final LevelPoseProviderExtension extension = (LevelPoseProviderExtension) level;
                pose = extension.sable$getPose(subLevel);
            }

            final Vector3dc from = pose.transformPositionInverse(JOMLConversion.toJOML(clipContext.getFrom()));
            final Vector3dc to = pose.transformPositionInverse(JOMLConversion.toJOML(clipContext.getTo()));

            if (helper.getContaining(level, from) != subLevel)
                continue; // we projected the ray inward, but the start is not in the plot. something is weird.


            final RayTraceContext subClipContext = new RayTraceContext(JOMLConversion.toMojang(from), JOMLConversion.toMojang(to), clipContext.block, clipContext.fluid, clipContext.collisionContext);
            final BlockRayTraceResult subResult = originalClip(subLevel.getLevel(), subClipContext);
            final double distance = subResult.getLocation().distanceTo(subClipContext.getFrom());

            if ((distance < minDistance || minResult.getType() == RayTraceResult.Type.MISS) && subResult.getType() != RayTraceResult.Type.MISS) {
                minResult = subResult;
                minDistance = distance;
            }
        }

        return minResult;
    }

    @Unique
    static @NotNull BlockRayTraceResult originalClip(final IBlockReader level, final RayTraceContext clipContext) {
        return IBlockReader.rayTraceBlocks(clipContext.getFrom(), clipContext.getTo(), clipContext, (clipContextx, blockPos) -> {
            final BlockState blockState = level.getBlockState(blockPos);
            final FluidState fluidState = level.getFluidState(blockPos);
            final Vector3d vec3 = clipContextx.getFrom();
            final Vector3d vec32 = clipContextx.getTo();
            final VoxelShape voxelShape = clipContextx.getBlockShape(blockState, level, blockPos);
            final BlockRayTraceResult blockHitResult = level.clipWithInteractionOverride(vec3, vec32, blockPos, voxelShape, blockState);
            final VoxelShape voxelShape2 = clipContextx.getFluidShape(fluidState, level, blockPos);
            final BlockRayTraceResult blockHitResult2 = voxelShape2.clip(vec3, vec32, blockPos);
            final double d = blockHitResult == null ? Double.MAX_VALUE : clipContextx.getFrom().squareDistanceTo(blockHitResult.getLocation());
            final double e = blockHitResult2 == null ? Double.MAX_VALUE : clipContextx.getFrom().squareDistanceTo(blockHitResult2.getLocation());
            return d <= e ? blockHitResult : blockHitResult2;
        }, clipContextx -> {
            final Vector3d vec3 = clipContextx.getFrom().subtract(clipContextx.getTo());
            return new BlockRayTraceResult(clipContextx.getTo(), Direction.getFacingFromVector(vec3.x, vec3.y, vec3.z), new BlockPos(clipContextx.getTo()), false);
        });
    }


}