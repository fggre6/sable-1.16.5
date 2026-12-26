package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes the bounding box used for touching nearby entities when riding an entity mounted to a sub-level
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerMixin extends LivingEntity {

    protected PlayerMixin(final EntityType<? extends LivingEntity> entityType, final World level) {
        super(entityType, level);
    }

    @Inject(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;getDeltaMovement()Lnet/minecraft/world/phys/org.joml.Vector3d;", ordinal = 1))
    private void sable$storeUpDeltaMovement(final org.joml.Vector3d vec3,
                                            final CallbackInfo ci,
                                            @Share("upDir") final LocalRef<org.joml.Vector3d> upDir,
                                            @Share("upDeltaMovement") final LocalRef<org.joml.Vector3d> upDeltaMovement) {
        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation(this, 1.0f);
        if (orientation == null) {
            return;
        }

        final org.joml.Vector3d dir = orientation.transform(new org.joml.Vector3d(OrientedBoundingBox3d.UP));
        upDir.set(new org.joml.Vector3d(dir));

        final org.joml.Vector3d deltaMovement = this.getDeltaMovement();
        upDeltaMovement.set(dir.mul(dir.dot(deltaMovement.x, deltaMovement.y, deltaMovement.z)));
    }

    @Redirect(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;setDeltaMovement(DDD)V"))
    private void sable$modifyTravelSetDeltaMovement(final PlayerEntity instance,
                                                    final double x,
                                                    final double y,
                                                    final double z,
                                                    @Share("upDir") final LocalRef<org.joml.Vector3d> upDir,
                                                    @Share("upDeltaMovement") final LocalRef<org.joml.Vector3d> upDeltaMovement) {
        if (upDeltaMovement.get() == null) {
            instance.setDeltaMovement(x, y, z);
            return;
        }

        final org.joml.Vector3d deltaMovement = this.getDeltaMovement();
        final double dot = upDir.get().dot(deltaMovement.x, deltaMovement.y, deltaMovement.z);

        final double scalar = 0.6;
        this.setDeltaMovement(deltaMovement
                .subtract(dot * upDir.get().x, dot * upDir.get().y, dot * upDir.get().z)
                .add(upDeltaMovement.get().x * scalar, upDeltaMovement.get().y * scalar, upDeltaMovement.get().z * scalar));
    }

    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AxisAlignedBB;minmax(Lnet/minecraft/world/phys/AxisAlignedBB;)Lnet/minecraft/world/phys/AxisAlignedBB;"))
    public AxisAlignedBB sable$fixRidingBoundingBox(final AxisAlignedBB usBoundingBox, AxisAlignedBB vehicleBoundingBox) {
        final Entity vehicle = this.getVehicle();
        final SubLevel vehicleSubLevel = Sable.HELPER.getContaining(vehicle);
        if (vehicleSubLevel == null) return usBoundingBox.minmax(vehicleBoundingBox);

        final BoundingBox3d bb = new BoundingBox3d(vehicleBoundingBox);
        vehicleBoundingBox = bb.transform(vehicleSubLevel.logicalPose(), bb).toMojang();

        return usBoundingBox.minmax(vehicleBoundingBox);
    }
}