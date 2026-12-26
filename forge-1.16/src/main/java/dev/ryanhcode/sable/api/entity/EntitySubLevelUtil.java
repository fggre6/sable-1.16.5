package dev.ryanhcode.sable.api.entity;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.index.SableTags;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;

/**
 * Utility for operations regarding entities and sub-levels
 */
public class EntitySubLevelUtil {

    /**
     * Kicks an entity out of a sub-level, including velocity and position.
     *
     * @param subLevel The sub-level to kick the entity out of
     * @param entity   The entity to kick
     */
    public static void kickEntity(final SubLevelAccess subLevel, final Entity entity) {
        final org.joml.Vector3d subLevelGainedVelo = new org.joml.Vector3d();

        subLevelGainedVelo.mul(1.0 / 20.0);

        final org.joml.Vector3d pos = JOMLConversion.toJOML(entity.position());
        org.joml.Vector3d anchor = new org.joml.Vector3d(0.0, 0.0, 0.0);

        entity.moveTo(
            subLevel.logicalPose().transformPosition(pos.add(anchor)).sub(anchor.x, anchor.y, anchor.z).x,
            subLevel.logicalPose().transformPosition(pos.add(anchor)).sub(anchor.x, anchor.y, anchor.z).y,
            subLevel.logicalPose().transformPosition(pos.add(anchor)).sub(anchor.x, anchor.y, anchor.z).z
        );
        entity.setDeltaMovement(JOMLConversion.toMojang(
            subLevel.logicalPose().transformNormal(JOMLConversion.toJOML(entity.getDeltaMovement()))
                .add(subLevelGainedVelo.x, subLevelGainedVelo.y, subLevelGainedVelo.z)
        ));
    }

    public static boolean shouldKick(final Entity entity) {
        try {
            return !entity.getType().is(SableTags.RETAIN_IN_SUB_LEVEL);
        } catch (RuntimeException e) {
            return true;
        }
    }

    @Nullable
    public static Quaterniondc getCustomEntityOrientation(final Entity entity, final float partialTicks) {
        return null;
    }

    public static boolean hasCustomEntityOrientation(final Entity entity) {
        return false;
    }
}
