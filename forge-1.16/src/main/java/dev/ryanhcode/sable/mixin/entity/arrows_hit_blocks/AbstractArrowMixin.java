package dev.ryanhcode.sable.mixin.entity.arrows_hit_blocks;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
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

    @Redirect(method = "onHitBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/projectile/AbstractArrowEntity;setDeltaMovement(Lnet/minecraft/util/math/vector/Vector3d;)V"))
    private void sable$setDeltaMovement(final AbstractArrowEntity arrow,
                                        final Vector3d difference,
                                        @Local(argsOnly = true) final BlockRayTraceResult blockHitResult,
                                        @Share("difference") final LocalRef<Vector3d> differenceRef,
                                        @Share("subLevel") final LocalRef<SubLevel> subLevelRef) {
        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(this.level, blockHitResult.getLocation());

        if (!(subLevelAccess instanceof SubLevel)) {
            arrow.setDeltaMovement(difference);
            return;
        }

        final SubLevel subLevel = (SubLevel) subLevelAccess;
        final Vector3d localPosition = JOMLConversion.toMojang(
                subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(this.position())));
        final Vector3d diff = blockHitResult.getLocation().subtract(localPosition);

        if (!this.level.isClientSide && !this.inGround && subLevel instanceof ServerSubLevel) {
            final RigidBodyHandle handle = RigidBodyHandle.of((ServerSubLevel) subLevel);
            if (handle != null) {
                final org.joml.Vector3d localImpulse = subLevel.logicalPose().transformNormalInverse(
                        JOMLConversion.toJOML(this.getDeltaMovement()));
                handle.applyImpulseAtPoint(JOMLConversion.toJOML(localPosition), localImpulse);
            }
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
        final Vector3d localPosition = JOMLConversion.toMojang(
                subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(this.position())));

        instance.setPosRaw(localPosition.x - nudge.x, localPosition.y - nudge.y, localPosition.z - nudge.z);

        final Vector3d vec3 = this.getDeltaMovement();
        final double d = MathHelper.sqrt(vec3.x * vec3.x + vec3.z * vec3.z);
        this.xRot = (float) (MathHelper.atan2(vec3.y, d) * 57.2957763671875);
        this.yRot = (float) (MathHelper.atan2(vec3.x, vec3.z) * 57.2957763671875);

        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Inject(method = "startFalling", at = @At("TAIL"))
    private void sable$startFalling(final CallbackInfo ci) {
        final SubLevelAccess subLevel = Sable.HELPER.getContaining(this);

        if (subLevel != null) {
            EntitySubLevelUtil.kickEntity(subLevel, this);
        }
    }

    @Redirect(method = "shouldFall", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;noCollision(Lnet/minecraft/util/math/AxisAlignedBB;)Z"))
    private boolean sable$noCollision(final World level, final AxisAlignedBB aabb) {
        final boolean original = level.noCollision(aabb);

        if (!original) return false;

        return CanFallAtleastHelper.canFallAtleastWithSubLevels(level, aabb) == null;
    }
}
