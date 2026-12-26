package dev.ryanhcode.sable.mixin.entity.parrot;

import dev.ryanhcode.sable.Sable;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.ParrotEntity;
import net.minecraft.entity.passive.ShoulderRidingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ParrotEntity.class)
public abstract class ParrotMixin extends ShoulderRidingEntity {

    protected ParrotMixin(final EntityType<? extends ShoulderRidingEntity> entityType, final World level) {
        super(entityType, level);
    }

    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/BlockPos;closerThan(Lnet/minecraft/dispenser/IPosition;D)Z"))
    public boolean closerToCenterThan(final BlockPos instance, final IPosition position, final double distance) {
        return Sable.HELPER.distanceSquaredWithSubLevels(this.level, new org.joml.Vector3d(position.x(), position.y(), position.z()), new org.joml.Vector3d(instance.getX() + 0.5, instance.getY() + 0.5, instance.getZ() + 0.5)) < distance * distance;
    }

}