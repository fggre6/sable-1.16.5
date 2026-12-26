package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.MobEntity;
import net.minecraft.pathfinding.NodeProcessor;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.16.5 适配说明：
 * - 1.16.5 的 MobEntity 没有 getBlockY()；WalkNodeProcessor#getStart 通过 getY()/getX()/getZ()/blockPosition() 计算起点，
 *   已改为重定向这些调用。
 * - canReachWithoutCollision 在 1.16.5 为 private boolean canReachWithoutCollision(PathPoint)。
 * - 不使用 @Share + @Redirect，改用 @Unique 字段保存本地坐标。
 */
@Mixin(WalkNodeProcessor.class)
public abstract class WalkNodeEvaluatorMixin extends NodeProcessor {

    @Unique
    private final org.joml.Vector3d sable$walkMobPosition = new org.joml.Vector3d();

    @Inject(method = "getStart", at = @At("HEAD"))
    private void sable$walkInit(final CallbackInfoReturnable<PathPoint> cir) {
        this.sable$walkUpdateMobPosition();
    }

    @Inject(method = "canReachWithoutCollision", at = @At("HEAD"))
    private void sable$walkCanReachWithoutCollisionInit(final CallbackInfoReturnable<Boolean> cir) {
        this.sable$walkUpdateMobPosition();
    }

    @Unique
    private void sable$walkUpdateMobPosition() {
        final SubLevelAccess trackingSubLevel = this.sable$getTrackingSubLevel();

        if (trackingSubLevel != null) {
            trackingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(this.mob.position()), this.sable$walkMobPosition);
        } else {
            this.sable$walkMobPosition.set(this.mob.getX(), this.mob.getY(), this.mob.getZ());
        }
    }

    @Unique
    private SubLevelAccess sable$getTrackingSubLevel() {
        return Sable.HELPER.getTrackingSubLevel(this.mob);
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getX()D"))
    private double sable$redirectGetX(final MobEntity mob) {
        return this.sable$walkMobPosition.x;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getZ()D"))
    private double sable$redirectGetZ(final MobEntity mob) {
        return this.sable$walkMobPosition.z;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getY()D"))
    private double sable$redirectGetY(final MobEntity mob) {
        return this.sable$walkMobPosition.y;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;blockPosition()Lnet/minecraft/util/math/BlockPos;"))
    private BlockPos sable$redirectBlockPosition(final MobEntity mob) {
        return new BlockPos(this.sable$walkMobPosition.x, this.sable$walkMobPosition.y, this.sable$walkMobPosition.z);
    }

    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getX()D"))
    private double sable$redirectGetX2(final MobEntity mob) {
        return this.sable$walkMobPosition.x;
    }

    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getZ()D"))
    private double sable$redirectGetZ2(final MobEntity mob) {
        return this.sable$walkMobPosition.z;
    }

    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getY()D"))
    private double sable$redirectGetY2(final MobEntity mob) {
        return this.sable$walkMobPosition.y;
    }

    @Redirect(method = "canReachWithoutCollision", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getBoundingBox()Lnet/minecraft/util/math/AxisAlignedBB;"))
    private AxisAlignedBB sable$redirectGetBoundingBox2(final MobEntity instance) {
        final SubLevelAccess trackingSubLevel = this.sable$getTrackingSubLevel();

        if (trackingSubLevel != null) {
            final org.joml.Vector3d localPosition = trackingSubLevel.logicalPose()
                    .transformPositionInverse(JOMLConversion.toJOML(this.mob.position()));
            final Vector3d offset = new Vector3d(
                    localPosition.x - this.mob.getX(),
                    localPosition.y - this.mob.getY(),
                    localPosition.z - this.mob.getZ()
            );
            return instance.getBoundingBox().move(offset);
        }

        return instance.getBoundingBox();
    }
}
