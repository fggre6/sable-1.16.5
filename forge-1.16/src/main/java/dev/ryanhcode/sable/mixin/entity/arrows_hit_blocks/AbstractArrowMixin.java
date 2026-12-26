package dev.ryanhcode.sable.mixin.entity.arrows_hit_blocks;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes the delta movement that arrows get & the direction they face when they hit blocks
 */
@Mixin(AbstractArrowEntity.class)
public abstract class AbstractArrowMixin extends Entity {

    @Shadow
    protected boolean inGround;

    public AbstractArrowMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @Redirect(method = "onHitBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/AbstractArrowEntity;setDeltaMovement(Lnet/minecraft/world/phys/Vector3d;)V"))
    private void sable$setDeltaMovement(final AbstractArrowEntity arrow,
                                        final Vector3d difference,
                                        @Local(argsOnly = true) final BlockRayTraceResult blockHitResult,
                                        @Share("difference") final LocalRef<Vector3d> differenceRef,
                                        @Share("subLevel") final LocalRef<SubLevel> subLevelRef) {
        final SubLevel subLevel = Sable.HELPER.getContaining(this.level(), blockHitResult.getLocation());

        if (subLevel == null) {
            arrow.setDeltaMovement(difference);
            return;
        }

        final Vector3d localPosition = subLevel.logicalPose().transformPositionInverse(this.position());
        final Vector3d diff = blockHitResult.getLocation().subtract(localPosition);

        if (!this.level().isClientSide && !this.inGround) {
            final Vector3d localImpulse = subLevel.logicalPose().transformNormalInverse(this.getDeltaMovement());
            RigidBodyHandle.of((ServerSubLevel) subLevel).applyImpulseAtPoint(localPosition, localImpulse);
        }

        arrow.setDeltaMovement(diff.x, diff.y, diff.z);
        differenceRef.set(diff);
        subLevelRef.set(subLevel);
    }

    @Redirect(method = "onHitBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/AbstractArrowEntity;setPosRaw(DDD)V"))
    private void sable$setPosRaw(final AbstractArrowEntity instance,
                                 final double x,
                                 final double y,
                                 final double z,
                                 @Share("subLevel") final LocalRef<SubLevel> subLevelRef,
                                 @Share("difference") final LocalRef<Vector3d> differenceRef) {
        final Vector3d difference = differenceRef.get();

        if (difference == null) {
            instance.setPosRaw(x, y, z);
            return;
        }

        final Vector3d nudge = difference.normalize().scale(0.05F);
        final SubLevel subLevel = subLevelRef.get();
        final Vector3d localPosition = subLevel.logicalPose().transformPositionInverse(this.position());

        instance.setPosRaw(localPosition.x - nudge.x, localPosition.y - nudge.y, localPosition.z - nudge.z);

        final Vector3d vec3 = this.getDeltaMovement();
        final double d = vec3.horizontalDistance();
        this.setXRot((float) (MathHelper.atan2(vec3.y, d) * 57.2957763671875));
        this.setYRot((float) (MathHelper.atan2(vec3.x, vec3.z) * 57.2957763671875));

        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Inject(method = "startFalling", at = @At("TAIL"))
    private void sable$startFalling(final CallbackInfo ci) {
        final SubLevel subLevel = Sable.HELPER.getContaining(this);

        if (subLevel != null) {
            EntitySubLevelUtil.kickEntity(subLevel, this);
        }
    }

    @Redirect(method = "shouldFall", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/World;noCollision(Lnet/minecraft/world/phys/AxisAlignedBB;)Z"))
    private boolean sable$noCollision(final World level, final AxisAlignedBB aabb) {
        final boolean original = level.noCollision(this, aabb);

        if (!original) return false;

        return CanFallAtleastHelper.canFallAtleastWithSubLevels(level, aabb) == null;
    }
}
