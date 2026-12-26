package dev.ryanhcode.sable.mixin.clip_overwrite;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinhelpers.clip_overwrite.ClipOverwriteHelper;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import java.util.function.Predicate;

/**
 * Overwrites raycasts to take sublevels into account
 *
 * TODO: The priority is currently higher simply to take priority over lithium, but usage of Lithium's raycast replacement alongside our sub-level stuff would be far nicer.
 */
@Mixin(value = IBlockReader.class, priority = 1100)
public interface BlockGetterMixin {

    /**
     * @author RyanH
     * @reason Overwrites raycasts to take sublevels into account
     */
    @Overwrite
    default BlockRayTraceResult clip(final RayTraceContext clipContext) {
        final IBlockReader self = (IBlockReader) this;

        final boolean doNotProject = clipContext instanceof ClipContextExtension
                && ((ClipContextExtension) clipContext).sable$doNotProject();
        if (!(this instanceof World) || doNotProject) {
            // If the level cannot have sublevels, use the original method
            return ClipOverwriteHelper.originalClip(self, clipContext);
        }

        final World level = (World) this;
        final ClipContextExtension extension = clipContext instanceof ClipContextExtension
                ? (ClipContextExtension) clipContext : null;

        final SubLevel ignoredSubLevel = extension != null ? extension.sable$getIgnoredSubLevel() : null;
        final Predicate<SubLevel> subLevelIgnoring = extension != null ? extension.sable$getSubLevelIgnoring() : null;

        final SableCompanion helper = Sable.HELPER;

        RayTraceContext projectContext = clipContext;

        // if the context is already within a sub-level, project outward
        final SubLevel fromSubLevel = (SubLevel) helper.getContaining(level, projectContext.getFrom());
        if (fromSubLevel != null) {
            Pose3dc pose = fromSubLevel.logicalPose();

            if (level instanceof LevelPoseProviderExtension) {
                final LevelPoseProviderExtension poseExtension = (LevelPoseProviderExtension) level;
                pose = poseExtension.sable$getPose(fromSubLevel);
            }

            final Vector3dc from = pose.transformPosition(JOMLConversion.toJOML(projectContext.getFrom()));
            projectContext = ClipOverwriteHelper.withEndpoints(projectContext, JOMLConversion.toMojang(from), projectContext.getTo());
        }

        final SubLevel toSubLevel = (SubLevel) helper.getContaining(level, projectContext.getTo());
        if (toSubLevel != null) {
            Pose3dc pose = toSubLevel.logicalPose();

            if (level instanceof LevelPoseProviderExtension) {
                final LevelPoseProviderExtension poseExtension = (LevelPoseProviderExtension) level;
                pose = poseExtension.sable$getPose(toSubLevel);
            }

            final Vector3dc to = pose.transformPosition(JOMLConversion.toJOML(projectContext.getTo()));
            projectContext = ClipOverwriteHelper.withEndpoints(projectContext, projectContext.getFrom(), JOMLConversion.toMojang(to));
        }

        BlockRayTraceResult minResult;
        double minDistance = Double.MAX_VALUE;

        if (extension != null && extension.sable$isIgnoreMainLevel()) {
            minResult = ClipOverwriteHelper.missResult(projectContext.getFrom(), projectContext.getTo());
        } else {
            minResult = ClipOverwriteHelper.originalClip(self, projectContext);
            minDistance = minResult.getLocation().distanceTo(projectContext.getFrom());
        }

        final BoundingBox3d bounds = new BoundingBox3d(
                JOMLConversion.toJOML(projectContext.getFrom()),
                JOMLConversion.toJOML(projectContext.getTo()));
        final Iterable<SubLevel> subLevels = helper.getAllIntersecting(level, bounds);

        for (final SubLevel subLevel : subLevels) {
            if (subLevel == ignoredSubLevel || (subLevelIgnoring != null && subLevelIgnoring.test(subLevel))) {
                continue; // skip the data we are ignoring
            }

            // Do the raycast within the data
            Pose3dc pose = subLevel.logicalPose();

            if (level instanceof LevelPoseProviderExtension) {
                final LevelPoseProviderExtension poseExtension = (LevelPoseProviderExtension) level;
                pose = poseExtension.sable$getPose(subLevel);
            }

            final Vector3dc from = pose.transformPositionInverse(JOMLConversion.toJOML(projectContext.getFrom()));
            final Vector3dc to = pose.transformPositionInverse(JOMLConversion.toJOML(projectContext.getTo()));

            if (helper.getContaining(level, from) != subLevel)
                continue; // we projected the ray inward, but the start is not in the plot. something is weird.

            final RayTraceContext subClipContext = ClipOverwriteHelper.withEndpoints(
                    projectContext, JOMLConversion.toMojang(from), JOMLConversion.toMojang(to));
            final BlockRayTraceResult subResult = ClipOverwriteHelper.originalClip(subLevel.getLevel(), subClipContext);
            final double distance = subResult.getLocation().distanceTo(subClipContext.getFrom());

            if ((distance < minDistance || minResult.getType() == RayTraceResult.Type.MISS) && subResult.getType() != RayTraceResult.Type.MISS) {
                minResult = subResult;
                minDistance = distance;
            }
        }

        return minResult;
    }
}