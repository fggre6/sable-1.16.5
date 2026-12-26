package dev.ryanhcode.sable.mixin.camera.camera_rotation;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * 1.16.5 port: the compass "angle" item property lives in the package-private
 * {@code ItemModelsProperties$2} class, whose helper is
 * {@code getAngleTo(Vector3d, Entity)} returning radians.
 * (1.21's {@code CompassItemPropertyFunction#getAngleFromEntityToPos(Entity, BlockPos)}
 * divides by 2*PI because the caller expects turns instead of radians.)
 */
@Mixin(targets = "net.minecraft.item.ItemModelsProperties$2")
public abstract class CompassItemPropertyFunctionMixin {

    /**
     * @author RyanH
     * @reason Take into account sub-levels
     */
    @Overwrite(aliases = {"func_239443_a_"})
    private double getAngleTo(final Vector3d localPos, final Entity entity) {
        double entityX = entity.getX();
        double entityZ = entity.getZ();

        final SableCompanion helper = Sable.HELPER;
        SubLevelAccess subLevel = helper.getContaining(entity);

        if (subLevel == null) {
            final Entity vehicle = entity.getVehicle();

            if (vehicle != null) {
                subLevel = helper.getContaining(vehicle);

                if (subLevel != null) {
                    final org.joml.Vector3d localEntityPos =
                            subLevel.lastPose().transformPositionInverse(JOMLConversion.toJOML(entity.position()));
                    entityX = localEntityPos.x;
                    entityZ = localEntityPos.z;
                }
            }
        }

        Vector3d targetPos = localPos;
        if (subLevel != null) {
            final org.joml.Vector3d localTargetPos =
                    subLevel.lastPose().transformPositionInverse(JOMLConversion.toJOML(localPos));
            targetPos = JOMLConversion.toMojang(localTargetPos);
        }

        return Math.atan2(targetPos.z() - entityZ, targetPos.x() - entityX);
    }

}
