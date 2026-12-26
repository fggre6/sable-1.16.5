package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.CreatureEntity;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Makes random position generation sub-level-aware by transforming the direction input
 * to local space and the result back to world space.
 * <p>
 * 1.16.5 adaptation: original targeted {@code generateRandomPosTowardDirection} which
 * doesn't exist in 1.16.5. Wrapping {@code getPosTowards} achieves the same sub-level
 * awareness at the public entry point.
 */
@Mixin(RandomPositionGenerator.class)
public class RandomPosMixin {

    @WrapMethod(method = "getPosTowards(Lnet/minecraft/entity/CreatureEntity;IILnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;")
    private static Vector3d sable$getPosTowards(final CreatureEntity mob, final int radius, final int verticalDistance, final Vector3d direction, final Operation<Vector3d> original) {
        final SubLevelAccess trackingSubLevel = Sable.HELPER.getTrackingSubLevel(mob);
        if (trackingSubLevel != null) {
            // Transform direction from world space to sub-level local space
            final org.joml.Vector3d localDir = trackingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(direction));
            final Vector3d transformedDirection = new Vector3d(localDir.x, localDir.y, localDir.z);
            // Call original with local-space direction
            final Vector3d result = original.call(mob, radius, verticalDistance, transformedDirection);
            if (result != null) {
                // Transform result back to world space
                final org.joml.Vector3d worldResult = trackingSubLevel.logicalPose().transformPosition(JOMLConversion.toJOML(result));
                return new Vector3d(worldResult.x, worldResult.y, worldResult.z);
            }
            return null;
        }
        return original.call(mob, radius, verticalDistance, direction);
    }

    @WrapMethod(method = "getLandPosTowards(Lnet/minecraft/entity/CreatureEntity;IILnet/minecraft/util/math/vector/Vector3d;)Lnet/minecraft/util/math/vector/Vector3d;")
    private static Vector3d sable$getLandPosTowards(final CreatureEntity mob, final int radius, final int verticalDistance, final Vector3d direction, final Operation<Vector3d> original) {
        final SubLevelAccess trackingSubLevel = Sable.HELPER.getTrackingSubLevel(mob);
        if (trackingSubLevel != null) {
            final org.joml.Vector3d localDir = trackingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(direction));
            final Vector3d transformedDirection = new Vector3d(localDir.x, localDir.y, localDir.z);
            final Vector3d result = original.call(mob, radius, verticalDistance, transformedDirection);
            if (result != null) {
                final org.joml.Vector3d worldResult = trackingSubLevel.logicalPose().transformPosition(JOMLConversion.toJOML(result));
                return new Vector3d(worldResult.x, worldResult.y, worldResult.z);
            }
            return null;
        }
        return original.call(mob, radius, verticalDistance, direction);
    }
}
