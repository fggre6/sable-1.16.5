package dev.ryanhcode.sable.mixin.entity.falling_block;

import dev.ryanhcode.sable.Sable;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.item.FallingBlockEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityMixin extends net.minecraft.entity.Entity {

    public FallingBlockEntityMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void sable$updatePositionForSubLevel(final CallbackInfo ci) {
        final Object trackingSubLevelAccess = Sable.HELPER.getTrackingSubLevel((net.minecraft.entity.Entity) (Object) this);
        if (trackingSubLevelAccess instanceof dev.ryanhcode.sable.sublevel.SubLevel) {
            final dev.ryanhcode.sable.sublevel.SubLevel trackingSubLevel = (dev.ryanhcode.sable.sublevel.SubLevel) trackingSubLevelAccess;
            final org.joml.Vector3d localPos = trackingSubLevel.logicalPose().transformPositionInverse(new org.joml.Vector3d(this.getX(), this.getY(), this.getZ()), new org.joml.Vector3d());
            this.setPos(localPos.x(), localPos.y(), localPos.z());
        }
    }

}
