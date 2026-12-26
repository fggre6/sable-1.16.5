package dev.ryanhcode.sable.mixin.entity.entity_sublevel_collision;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerMixin extends LivingEntity {

    @Shadow public float bob;

    @Shadow @Final private PlayerAbilities abilities;

    @Shadow protected abstract boolean isStayingOnGroundSurface();

    @Shadow protected abstract boolean isAboveGround(float f);

    @Shadow protected abstract boolean canFallAtLeast(double d, double e, float f);

    protected PlayerMixin(final EntityType<? extends LivingEntity> entityType, final World level) {
        super(entityType, level);
    }

    @Inject(method = "maybeBackOffFromEdge", at = @At("HEAD"), cancellable = true)
    private void sable$maybeBackOffFromEdge(final org.joml.Vector3d movement, final MoverType moverType, final CallbackInfoReturnable<org.joml.Vector3d> cir) {
        final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(this);

        if (trackingSubLevel != null) {
            final float maxUpStep = this.maxUpStep();
            if (!this.abilities.flying
                    && !(movement.y > 0.0)
                    && (moverType == MoverType.SELF || moverType == MoverType.PLAYER)
                    && this.isStayingOnGroundSurface()
                    && this.isAboveGround(maxUpStep)
            ) {
                final Pose3dc pose = trackingSubLevel.lastPose();

                final double originalYaw = pose.orientation().getEulerAnglesYXZ(new org.joml.Vector3d()).y;
                final Quaterniondc frameOrientation = new Quaterniond().rotateY(originalYaw);
//                final Quaterniondc frameOrientation = new Quaterniond(pose.orientation());

                final Vector3dc localMovement = frameOrientation.transformInverse(new org.joml.Vector3d(movement.x, 0.0, movement.z));

                double xMovement = localMovement.x();
                double zMovement = localMovement.z();
                final double step = 0.05;

                final double signedStep = Math.signum(xMovement) * step;


                final double i;

                // reduce
                for (i = Math.signum(zMovement) * step; xMovement != 0.0 && this.sable$wouldSlideOff(xMovement, 0.0, maxUpStep, frameOrientation); xMovement -= signedStep) {
                    if (Math.abs(xMovement) <= step) {
                        xMovement = 0.0;
                        break;
                    }
                }

                while (zMovement != 0.0 && this.sable$wouldSlideOff(0.0, zMovement, maxUpStep, frameOrientation)) {
                    if (Math.abs(zMovement) <= step) {
                        zMovement = 0.0;
                        break;
                    }

                    zMovement -= i;
                }

                while (xMovement != 0.0 && zMovement != 0.0 && this.sable$wouldSlideOff(xMovement, zMovement, maxUpStep, frameOrientation)) {
                    if (Math.abs(xMovement) <= step) {
                        xMovement = 0.0;
                    } else {
                        xMovement -= signedStep;
                    }

                    if (Math.abs(zMovement) <= step) {
                        zMovement = 0.0;
                    } else {
                        zMovement -= i;
                    }
                }

                final org.joml.Vector3d globalMovement = frameOrientation.transform(new org.joml.Vector3d(xMovement, 0.0, zMovement));
                final org.joml.Vector3d finalMovement = new org.joml.Vector3d(globalMovement.x, movement.y, globalMovement.z);

                cir.setReturnValue(finalMovement);
            }
        }
    }

    @Unique
    private boolean sable$wouldSlideOff(final double localXMovement, final double localZMovement, final float fallDistance, final Quaterniondc frameOrientation) {
        final org.joml.Vector3d movement = new org.joml.Vector3d(localXMovement, 0.0, localZMovement);
        frameOrientation.transform(movement);

        final double xMovement = movement.x;
        final double zMovement = movement.z;

        final AxisAlignedBB bounds = this.getBoundingBox();
        final AxisAlignedBB boundsToCheck = new AxisAlignedBB(bounds.minX + xMovement, bounds.minY - (double) fallDistance - 1.0E-5F, bounds.minZ + zMovement, bounds.maxX + xMovement, bounds.minY, bounds.maxZ + zMovement);

        return CanFallAtleastHelper.canFallAtleastWithSubLevels(this.level(), boundsToCheck) == null;
    }

    @Redirect(method = "canFallAtLeast", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/World;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AxisAlignedBB;)Z"))
    private boolean sable$noCollision(final World level, final Entity entity, final AxisAlignedBB aabb) {
        final boolean original = level.noCollision(entity, aabb);

        if (!original) return false;

        return CanFallAtleastHelper.canFallAtleastWithSubLevels(level, aabb) == null;
    }
}