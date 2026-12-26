package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.effects;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.particles.IParticleData;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow(aliases = {"field_70146_Z"})
    @Final
    protected Random random;
    @Shadow(aliases = {"field_233558_ap_"})
    private BlockPos blockPosition;

    // TODO: 1.16.5 does not have position() returning org.joml.Vector3d; use getPositionVec() instead
    // @Shadow(aliases = {"func_213303_ch"})
    // public abstract org.joml.Vector3d position();

    // TODO: getOnPosLegacy does not exist in 1.16.5
    // @Shadow @Deprecated public abstract BlockPos getOnPosLegacy();

    // 1.16.5: level is a field, not a method
    // @Shadow public abstract World level();

    @Shadow(aliases = {"func_213322_ci"})
    public abstract net.minecraft.util.math.vector.Vector3d getDeltaMovement();

    @Shadow(aliases = {"func_226277_ct_"})
    public abstract double getX();

    @Shadow(aliases = {"func_226281_cx_"})
    public abstract double getZ();

    @Shadow(aliases = {"func_233580_cy_"})
    public abstract BlockPos blockPosition();

    // TODO: mainSupportingBlockPos does not exist in 1.16.5
    // @Shadow public Optional<BlockPos> mainSupportingBlockPos;

    @Inject(method = "spawnSprintParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/BlockState;", shift = At.Shift.AFTER))
    private void sable$spawnSprintParticle(final CallbackInfo ci, @Local(ordinal = 0) final BlockPos blockPos, @Share("localPosition") final LocalRef<org.joml.Vector3d> localPosition) {
        final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(((Entity)(Object)this).level, blockPos);

        final org.joml.Vector3d feetPos = Sable.HELPER.getFeetPos((Entity) (Object) this, 0.0f);
        localPosition.set(feetPos);

        if (subLevel != null) {
            localPosition.set(subLevel.logicalPose().transformPositionInverse(feetPos));
        }
    }

    // 1.16.5 spawnSprintParticle calls getX/getY/getZ at the very start (to compute
    // blockPos) BEFORE the @Inject at World.getBlockState sets localPosition. Fall back
    // to the real coordinates while localPosition is still null.
    @Redirect(method = "spawnSprintParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getX()D"))
    private double sable$getX(final Entity entity, @Share("localPosition") final LocalRef<org.joml.Vector3d> localPosition) {
        final org.joml.Vector3d pos = localPosition.get();
        return pos == null ? entity.getX() : pos.x;
    }

    @Redirect(method = "spawnSprintParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getZ()D"))
    private double sable$getZ(final Entity entity, @Share("localPosition") final LocalRef<org.joml.Vector3d> localPosition) {
        final org.joml.Vector3d pos = localPosition.get();
        return pos == null ? entity.getZ() : pos.z;
    }

    @Redirect(method = "spawnSprintParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getY()D"))
    private double sable$getY(final Entity entity, @Share("localPosition") final LocalRef<org.joml.Vector3d> localPosition) {
        final org.joml.Vector3d pos = localPosition.get();
        return pos == null ? entity.getY() : pos.y;
    }


    @Redirect(method = "spawnSprintParticle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;addParticle(Lnet/minecraft/particles/IParticleData;DDDDDD)V"))
    private void sable$addParticle(final World instance, final IParticleData particleOptions, final double d, final double e, final double f, final double g, final double h, final double i, @Share("localPosition") final LocalRef<org.joml.Vector3d> localPosition, @Local(ordinal = 0) final BlockPos pos) {
        final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(((Entity)(Object)this).level, pos);

        if (subLevel == null) {
            instance.addParticle(particleOptions, d, e, f, g, h, i);
            return;
        }

        org.joml.Vector3d upDir = new org.joml.Vector3d(0, 1, 0);

        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation((Entity) (Object) this, 1.0f);
        if (orientation != null) {
            final org.joml.Vector3d upDirJOML = orientation.transform(OrientedBoundingBox3d.UP, new org.joml.Vector3d());
            upDir = upDirJOML;
        }

        // magic number offset in original is 0.1
        final org.joml.Vector3d p = new org.joml.Vector3d(d, e - 0.1, f).add(subLevel.logicalPose().transformNormalInverse(new org.joml.Vector3d(upDir).mul(0.1)));
        org.joml.Vector3d v = subLevel.logicalPose().transformNormalInverse(new org.joml.Vector3d(g, h, i));

        if (orientation != null) {
            v = JOMLConversion.toJOML(this.getDeltaMovement()).mul(-4.0);

            final double dot = v.dot(upDir);
            v = v.sub(upDir.x * dot, upDir.y * dot, upDir.z * dot).add(upDir.x * 1.5, upDir.y * 1.5, upDir.z * 1.5);
        }

        instance.addParticle(particleOptions, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    /**
     * Makes getOnPos fall back on a simple, single block check when standing on a sub-level
     */
    @Inject(method = "getOnPos()Lnet/minecraft/util/math/BlockPos;", at = @At("HEAD"), cancellable = true)
    private void sable$preGetOnPos(final CallbackInfoReturnable<BlockPos> cir) {
        final float distance = 0.96666664f; // 1.16.5 getOnPos has no parameter; use default offset
        final SubLevel trackingSubLevel = (SubLevel) Sable.HELPER.getTrackingSubLevel((Entity) (Object) this);
        final org.joml.Vector3d feetPos = Sable.HELPER.getFeetPos((Entity) (Object) this, Math.max(0.1f, distance));

        if (trackingSubLevel != null) {
            final org.joml.Vector3d localPos = trackingSubLevel.logicalPose().transformPositionInverse(feetPos);
            cir.setReturnValue(new BlockPos(localPos.x, localPos.y, localPos.z));
            return;
        }

        // TODO: 1.16.5 does not have mainSupportingBlockPos; always check for intersecting sub-levels
        {
            final BoundingBox3d bounds = new BoundingBox3d(this.blockPosition);
            bounds.expand(distance, bounds);

            final Iterable<SubLevel> intersectingSubLevels = Sable.HELPER.getAllIntersecting(((Entity)(Object)this).level, bounds);

            for (final SubLevel subLevel : intersectingSubLevels) {
                final org.joml.Vector3d localPos = subLevel.logicalPose().transformPositionInverse(feetPos);
                final BlockPos localBlockPos = new BlockPos(localPos.x, localPos.y, localPos.z);

                // TODO: This should check if the collision shape is not empty, not if it's air
                if (!((Entity)(Object)this).level.getBlockState(localBlockPos).isAir()) {
                    cir.setReturnValue(localBlockPos);
                    return;
                }
            }
        }
    }

}