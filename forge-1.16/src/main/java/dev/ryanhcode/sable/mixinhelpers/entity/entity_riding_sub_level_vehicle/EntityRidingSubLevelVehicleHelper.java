package dev.ryanhcode.sable.mixinhelpers.entity.entity_riding_sub_level_vehicle;

import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Vector3d;
public class EntityRidingSubLevelVehicleHelper {

    /**
     * Returns the transformed, or "kicked" position of an entity riding a vehicle in a sub-level.
     * We transform the entity by its eye position instead of its normal position.
     */
    public static Vector3d kickRidingEntity(final Entity entity, final SubLevel subLevel) {
        if (EntitySubLevelUtil.shouldKick(entity)) {
            return kickRidingEntity(entity, entity.position(), subLevel);
        }

        return entity.position();
    }

    public static Vector3d kickRidingEntity(final Entity entity, final Vector3d position, final SubLevel subLevel) {
        final Vector3d eyePosition = entity.getEyePosition(1.0F);
        final Vector3d feetPosition = entity.position();

        // 1.16.5: Mojang Vector3d is not a JOML Vector3dc; convert explicitly.
        final org.joml.Vector3d input = new org.joml.Vector3d(
                position.x + eyePosition.x - feetPosition.x,
                position.y + eyePosition.y - feetPosition.y,
                position.z + eyePosition.z - feetPosition.z);
        final org.joml.Vector3d transformed = subLevel.logicalPose().transformPosition(input);
        return JOMLConversion.toMojang(transformed).add(feetPosition.subtract(eyePosition));
    }
}