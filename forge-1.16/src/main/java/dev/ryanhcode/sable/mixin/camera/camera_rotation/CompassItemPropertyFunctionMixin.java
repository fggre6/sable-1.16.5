package dev.ryanhcode.sable.mixin.camera.camera_rotation;

import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.item.ItemModelsProperties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(ItemModelsProperties.Angle.class)
public abstract class CompassItemPropertyFunctionMixin {

    /**
     * @author RyanH
     * @reason Take into account sub-levels
     */
    @Overwrite
    private double getAngleFromEntityToPos(final Entity entity, final BlockPos pos) {
        Vector3d localPos = Vector3d.atCenterOf(pos);
        double entityX = entity.getX();
        double entityZ = entity.getZ();

        final ActiveSableCompanion helper = Sable.HELPER;
        SubLevel subLevel = helper.getContaining(entity);

        if (subLevel == null) {
            final Entity vehicle = entity.getVehicle();

            if (vehicle != null) {
                subLevel = helper.getContaining(vehicle);

                if (subLevel != null) {
                    final Vector3d localEntityPos = subLevel.lastPose().transformPositionInverse(entity.position());
                    entityX = localEntityPos.x;
                    entityZ = localEntityPos.z;
                }
            }
        }

        if (subLevel != null) {
            localPos = subLevel.lastPose().transformPositionInverse(localPos);
        }

        return Math.atan2(localPos.z() - entityZ, localPos.x() - entityX) / (float) (Math.PI * 2);
    }

}