package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.MobEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.NodeProcessor;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WalkNodeProcessor.class)
public abstract class WalkNodeEvaluatorMixin extends NodeProcessor {

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getBlockY()I"))
    private int sable$redirectGetBlockY(final MobEntity mob) {
        final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(mob);

        if (trackingSubLevel != null) {
            return MathHelper.floor(trackingSubLevel.logicalPose().transformPositionInverse(mob.position()).y);
        } else {
            return mob.getBlockY();
        }
    }
    @Inject(method = "getStart", at = @At("HEAD"))
    private void sable$init(final CallbackInfoReturnable<PathPoint> cir, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        final SubLevel trackingSubLevel = this.sable$getTrackingSubLevel();

        if (trackingSubLevel != null) {
            mobPosition.set(trackingSubLevel.logicalPose().transformPositionInverse(this.mob.position()));
        } else {
            mobPosition.set(this.mob.position());
        }
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getX()D"))
    private double sable$redirectGetX(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().x;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getZ()D"))
    private double sable$redirectGetZ(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().z;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getY()D"))
    private double sable$redirectGetY(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().y;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;blockPosition()Lnet/minecraft/util/math/BlockPos;"))
    private BlockPos sable$redirectBlockPosition(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return BlockPos.containing(mobPosition.get());
    }


    @Inject(method = "canReachWithoutCollision", at = @At("HEAD"))
    private void sable$canReachWithoutCollision(final CallbackInfoReturnable<Boolean> cir, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        final SubLevel trackingSubLevel = this.sable$getTrackingSubLevel();

        if (trackingSubLevel != null) {
            mobPosition.set(trackingSubLevel.logicalPose().transformPositionInverse(this.mob.position()));
        } else {
            mobPosition.set(this.mob.position());
        }
    }

    @Unique
    private SubLevel sable$getTrackingSubLevel() {
        return Sable.HELPER.getTrackingSubLevel(this.mob);
    }


    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getX()D"))
    private double sable$redirectGetX2(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().x;
    }

    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getZ()D"))
    private double sable$redirectGetZ2(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().z;
    }

    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getY()D"))
    private double sable$redirectGetY2(final MobEntity mob, @Share("mobPosition") final LocalRef<Vector3d> mobPosition) {
        return mobPosition.get().y;
    }

    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getBoundingBox()Lnet/minecraft/util/math/AxisAlignedBB;"))
    private AxisAlignedBB sable$canReachWithoutCollision(final MobEntity instance) {
        final SubLevel trackingSubLevel = this.sable$getTrackingSubLevel();

        if (trackingSubLevel != null) {
            return instance.getBoundingBox().move(trackingSubLevel.logicalPose().transformPositionInverse(this.mob.position()).subtract(this.mob.position()));
        }

        return instance.getBoundingBox();
    }
}