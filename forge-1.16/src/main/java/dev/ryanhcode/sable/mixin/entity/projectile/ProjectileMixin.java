package dev.ryanhcode.sable.mixin.entity.projectile;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LivingEntityMovementExtension;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProjectileEntity.class)
public abstract class ProjectileMixin extends Entity {

    public ProjectileMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @WrapOperation(method = "shootFromRotation", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/ProjectileEntity;shoot(DDDFF)V"))
    private void sable$zeroVelocityBeforeShooting(final ProjectileEntity instance, final double x, final double y, final double z, final float velocity, final float inaccuracy, final Operation<Void> original, @Local(argsOnly = true) final Entity shooter) {
        final SubLevelAccess containing = (SubLevelAccess) Sable.HELPER.getVehicleSubLevel(shooter);

        if (containing == null) {
            original.call(instance, x, y, z, velocity, inaccuracy);
            return;
        }

        final org.joml.Vector3d out = containing.logicalPose().transformNormal(new org.joml.Vector3d(x, y, z));
        original.call(instance, out.x, out.y, out.z, velocity, inaccuracy);
    }

    @Inject(method = "shootFromRotation", at = @At("TAIL"))
    private void sable$shootFromRotation(final Entity entity, final float x, final float y, final float z, final float i, final float j, final CallbackInfo ci) {
        if (entity instanceof LivingEntityMovementExtension) {
            final LivingEntityMovementExtension extension = (LivingEntityMovementExtension) entity;
            this.setDeltaMovement(this.getDeltaMovement().add(JOMLConversion.toMojang(extension.sable$getInheritedVelocity())));
        }
    }

}