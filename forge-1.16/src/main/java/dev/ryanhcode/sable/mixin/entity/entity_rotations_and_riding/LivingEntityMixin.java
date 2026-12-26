package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {

    @Shadow protected abstract float getJumpPower();

    public LivingEntityMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    public void sable$jumpFromGround(final CallbackInfo ci) {
        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation(this, 1.0f);
        if (orientation == null) return;

        final float power = this.getJumpPower();
        if (!(power <= 1.0E-5F)) {
            final org.joml.Vector3d deltaMovement = JOMLConversion.toJOML(this.getDeltaMovement());
            final org.joml.Vector3d up = orientation.transform(OrientedBoundingBox3d.UP, new org.joml.Vector3d());
            deltaMovement.fma(-up.dot(deltaMovement), up).fma(power, up);
            this.setDeltaMovement(deltaMovement.x, deltaMovement.y, deltaMovement.z);

            if (this.isSprinting()) {
                final float yRot = this.getYRot() * (float) (Math.PI / 180.0);
                final org.joml.Vector3d horizontalImpulse = new org.joml.Vector3d(
                        (double) (-MathHelper.sin(yRot)) * 0.2, 0.0, (double) MathHelper.cos(yRot) * 0.2);
                // 1.16.5 has no Entity#addDeltaMovement(Vector3d).
                this.setDeltaMovement(this.getDeltaMovement().add(
                        JOMLConversion.toMojang(orientation.transform(horizontalImpulse))));
            }

            this.hasImpulse = true;
        }

        ci.cancel();
    }

    // 1.16.5: LivingEntity#dismountVehicle(Entity) calls Entity#teleportTo(DDD) instead of dismountTo.
    @Redirect(method = "dismountVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;teleportTo(DDD)V"))
    public void sable$onDismountVehicle(final LivingEntity instance, final double x, final double y, final double z, @Local(argsOnly = true) final Entity vehicle) {
        final org.joml.Vector3d dismountPosition = new org.joml.Vector3d(x, y, z);
        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(instance.level, dismountPosition);

        if (!(subLevelAccess instanceof SubLevel)) {
            instance.teleportTo(x, y, z);
            return;
        }

        final org.joml.Vector3d pos = subLevelAccess.logicalPose().transformPosition(dismountPosition);
        instance.teleportTo(pos.x, pos.y, pos.z);
    }

    // 1.16.5: LivingEntity#dismountVehicle has no Math.max call; injection is optional (safe no-op).
    @Redirect(method = "dismountVehicle", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(DD)D"), require = 0)
    public double sable$maxAltitude(final double a, final double b, @Local(argsOnly = true) final Entity vehicle) {
        final Vector3d vehiclePos = JOMLConversion.toJOML(vehicle.position());
        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(vehicle);

        if (subLevelAccess instanceof SubLevel) {
            return Math.max(this.getY(), subLevelAccess.logicalPose().transformPosition(vehiclePos).y);
        } else {
            return Math.max(a, b);
        }
    }

}
