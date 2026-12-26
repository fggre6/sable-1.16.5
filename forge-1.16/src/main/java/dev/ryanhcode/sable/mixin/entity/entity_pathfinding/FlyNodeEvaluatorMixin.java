package dev.ryanhcode.sable.mixin.entity.entity_pathfinding;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.MobEntity;
import net.minecraft.pathfinding.FlyingNodeProcessor;
import net.minecraft.pathfinding.NodeProcessor;
import net.minecraft.pathfinding.PathPoint;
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
 * - 1.16.5 的 MobEntity 没有 getBlockY()；FlyingNodeProcessor#getStart 直接使用 getY()/getX()/getZ()/blockPosition()。
 * - 1.18+ 的 NodeEvaluator#iteratePathfindingStartNodeCandidatePositions 在 1.16.5 不存在，
 *   对应的起始节点候选逻辑内嵌在 FlyingNodeProcessor#getStart 内，已通过重定向把坐标本地化（安全降级）。
 * - 不使用 @Share + @Redirect（1.16.5 MixinExtras + @Redirect 组合兼容性差），改用 @Unique 字段保存本地坐标。
 */
@Mixin(FlyingNodeProcessor.class)
public abstract class FlyNodeEvaluatorMixin extends NodeProcessor {

    @Unique
    private final org.joml.Vector3d sable$flyMobPosition = new org.joml.Vector3d();

    @Inject(method = "getStart", at = @At("HEAD"))
    private void sable$flyInit(final CallbackInfoReturnable<PathPoint> cir) {
        this.sable$flyUpdateMobPosition();
    }

    @Unique
    private void sable$flyUpdateMobPosition() {
        final SubLevelAccess trackingSubLevel = Sable.HELPER.getTrackingSubLevel(this.mob);

        if (trackingSubLevel != null) {
            trackingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(this.mob.position()), this.sable$flyMobPosition);
        } else {
            this.sable$flyMobPosition.set(this.mob.getX(), this.mob.getY(), this.mob.getZ());
        }
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getX()D"))
    private double sable$flyRedirectGetX(final MobEntity mob) {
        return this.sable$flyMobPosition.x;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getY()D"))
    private double sable$flyRedirectGetY(final MobEntity mob) {
        return this.sable$flyMobPosition.y;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getZ()D"))
    private double sable$flyRedirectGetZ(final MobEntity mob) {
        return this.sable$flyMobPosition.z;
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;blockPosition()Lnet/minecraft/util/math/BlockPos;"))
    private BlockPos sable$flyRedirectBlockPosition(final MobEntity mob) {
        return new BlockPos(this.sable$flyMobPosition.x, this.sable$flyMobPosition.y, this.sable$flyMobPosition.z);
    }

    @Redirect(method = "getStart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;getBoundingBox()Lnet/minecraft/util/math/AxisAlignedBB;"))
    private AxisAlignedBB sable$flyRedirectGetBoundingBox(final MobEntity mob) {
        if (Sable.HELPER.getTrackingSubLevel(mob) == null) {
            return mob.getBoundingBox();
        }

        final Vector3d offset = new Vector3d(
                this.sable$flyMobPosition.x - mob.getX(),
                this.sable$flyMobPosition.y - mob.getY(),
                this.sable$flyMobPosition.z - mob.getZ()
        );
        return mob.getBoundingBox().move(offset);
    }
}
