package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes the bounding box used for touching nearby entities when riding an entity mounted to a sub-level
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerMixin extends LivingEntity {

    protected PlayerMixin(final EntityType<? extends LivingEntity> entityType, final World level) {
        super(entityType, level);
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;getDeltaMovement()Lnet/minecraft/util/math/vector/Vector3d;", ordinal = 1))
    private Vector3d sable$storeUpDeltaMovement(final PlayerEntity instance,
                                                @Share("upDir") final LocalRef<org.joml.Vector3d> upDir,
                                                @Share("upDeltaMovement") final LocalRef<org.joml.Vector3d> upDeltaMovement) {
        final Vector3d deltaMovement = instance.getDeltaMovement();
        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation(instance, 1.0f);
        if (orientation != null) {
            final org.joml.Vector3d dir = orientation.transform(new org.joml.Vector3d(OrientedBoundingBox3d.UP));
            upDir.set(new org.joml.Vector3d(dir));
            upDeltaMovement.set(dir.mul(dir.dot(JOMLConversion.toJOML(deltaMovement))));
        }
        return deltaMovement;
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;setDeltaMovement(DDD)V"))
    private void sable$modifyTravelSetDeltaMovement(final PlayerEntity instance,
                                                    final double x,
                                                    final double y,
                                                    final double z,
                                                    @Share("upDir") final LocalRef<org.joml.Vector3d> upDir,
                                                    @Share("upDeltaMovement") final LocalRef<org.joml.Vector3d> upDeltaMovement) {
        if (upDeltaMovement.get() == null || upDir.get() == null) {
            instance.setDeltaMovement(x, y, z);
            return;
        }

        final org.joml.Vector3d deltaMovement = JOMLConversion.toJOML(this.getDeltaMovement());
        final double dot = upDir.get().dot(deltaMovement);

        final double scalar = 0.6;
        this.setDeltaMovement(JOMLConversion.toMojang(deltaMovement
                .subtract(dot * upDir.get().x, dot * upDir.get().y, dot * upDir.get().z)
                .add(upDeltaMovement.get().x * scalar, upDeltaMovement.get().y * scalar, upDeltaMovement.get().z * scalar)));
    }

    // 1.16.5: PlayerEntity#aiStep has no AxisAlignedBB#minmax call; require = 0 safely degrades.
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/AxisAlignedBB;minmax(Lnet/minecraft/util/math/AxisAlignedBB;)Lnet/minecraft/util/math/AxisAlignedBB;"), require = 0)
    public AxisAlignedBB sable$fixRidingBoundingBox(final AxisAlignedBB usBoundingBox, final AxisAlignedBB vehicleBoundingBox) {
        final Entity vehicle = this.getVehicle();
        final SubLevelAccess vehicleSubLevel = Sable.HELPER.getContaining(vehicle);
        if (vehicleSubLevel == null) return usBoundingBox.minmax(vehicleBoundingBox);

        final BoundingBox3d bb = new BoundingBox3d(vehicleBoundingBox);
        final AxisAlignedBB transformed = bb.transform(vehicleSubLevel.logicalPose(), bb).toAABB();

        return usBoundingBox.minmax(transformed);
    }
}
