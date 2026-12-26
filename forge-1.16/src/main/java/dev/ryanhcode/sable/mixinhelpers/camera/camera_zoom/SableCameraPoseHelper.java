package dev.ryanhcode.sable.mixinhelpers.camera.camera_zoom;

import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * 1.16.5 bridge for sub-level pose suppliers used by the camera zoom/rotation mixins.
 * Degrades safely to {@link SubLevelAccess#logicalPose()} / no-op when the
 * {@code clip_overwrite} mixins (LevelPoseProviderExtension) are not enabled.
 */
public final class SableCameraPoseHelper {

    private SableCameraPoseHelper() {
    }

    public static Pose3dc renderPose(final SubLevelAccess subLevel) {
        return renderPose(subLevel, 0.0f);
    }

    public static Pose3dc renderPose(final SubLevelAccess subLevel, final float partialTick) {
        if (subLevel instanceof ClientSubLevelAccess) {
            return ((ClientSubLevelAccess) subLevel).renderPose(partialTick);
        }
        if (subLevel instanceof ClientSubLevel) {
            return ((ClientSubLevel) subLevel).renderPose(partialTick);
        }
        return subLevel.logicalPose();
    }

    public static Pose3dc renderPose(final SubLevelAccess subLevel, final float partialTick, final boolean useRender) {
        if (!useRender) return subLevel.logicalPose();
        return renderPose(subLevel, partialTick);
    }

    @Nullable
    public static LevelPoseProviderExtension poseExtension(@Nullable final Object level) {
        return level instanceof LevelPoseProviderExtension ? (LevelPoseProviderExtension) level : null;
    }

    /**
     * Returns the pose provider for entities in the given level.
     */
    public static Function<SubLevelAccess, Pose3dc> poseProvider(@Nullable final World level,
                                                                 final float partialTick) {
        final LevelPoseProviderExtension extension = poseExtension(level);
        if (extension == null) {
            return (subLevel) -> renderPose(subLevel, partialTick, true);
        }
        return (subLevel) -> {
            if (subLevel instanceof SubLevel) {
                return extension.sable$getPose((SubLevel) subLevel);
            }
            return renderPose(subLevel, partialTick, true);
        };
    }

    /**
     * Pushes a render-pose supplier onto the level pose stack if available.
     * @return true if a supplier was actually pushed (and must be popped)
     */
    public static boolean pushRenderPoseSupplier(@Nullable final Object level, final float partialTick) {
        final LevelPoseProviderExtension extension = poseExtension(level);
        if (extension == null) return false;
        extension.sable$pushPoseSupplier((final SubLevel subLevel) -> renderPose((SubLevelAccess) subLevel, partialTick, true));
        return true;
    }

    public static void popPoseSupplier(@Nullable final Object level, final boolean pushed) {
        if (!pushed) return;
        final LevelPoseProviderExtension extension = poseExtension(level);
        if (extension != null) {
            extension.sable$popPoseSupplier();
        }
    }
}
