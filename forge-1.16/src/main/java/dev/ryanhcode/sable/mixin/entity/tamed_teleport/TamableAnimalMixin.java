package dev.ryanhcode.sable.mixin.entity.tamed_teleport;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.math.OrientedBoundingBox3d;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.16.5 适配说明：
 * 1.16.5 中 TameableEntity 没有 maybeTeleportTo/canTeleportTo（1.17+ 才移入 TameableAnimal），
 * 宠物的传送逻辑位于 FollowOwnerGoal#maybeTeleportTo(int,int,int) -> canTeleportTo(BlockPos)。
 * 因此将 mixin 目标改为 FollowOwnerGoal，并包装其 canTeleportTo 调用。
 */
@Mixin(FollowOwnerGoal.class)
public class TamableAnimalMixin {

    @Shadow(aliases = {"field_75338_d"})
    @Final
    private TameableEntity tamable;

    @Unique
    private static final BoundingBox3d sable$BOX = new BoundingBox3d();

    @WrapOperation(method = "maybeTeleportTo", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/ai/goal/FollowOwnerGoal;canTeleportTo(Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean sable$blockPosition(final FollowOwnerGoal instance, final BlockPos blockPos, final Operation<Boolean> original) {
        final TameableEntity tameable = this.tamable;
        final LivingEntity owner = tameable.getOwner();
        final SubLevelAccess subLevel = owner == null ? null : Sable.HELPER.getTrackingSubLevel(owner);

        if (subLevel != null) {
            final Vector3d blockCenter = Vector3d.atCenterOf(blockPos);
            final org.joml.Vector3d localPos = subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(blockCenter));
            final BlockPos pos = new BlockPos(localPos.x, localPos.y, localPos.z);

            if (original.call(instance, pos)) {
                final double dot = subLevel.logicalPose()
                        .transformNormal(new org.joml.Vector3d(0, 1, 0))
                        .dot(OrientedBoundingBox3d.UP);

                if (dot > 0.85) {
                    return true;
                }
            }
        }

        sable$BOX.set(tameable.getBoundingBox().move(blockPos.subtract(tameable.blockPosition())));
        final Iterable<SubLevel> subLevels = Sable.HELPER.getAllIntersecting(tameable.level, sable$BOX);

        for (final SubLevel subLevel1 : subLevels) {
            final org.joml.Vector3d center = sable$BOX.center(new org.joml.Vector3d());
            final org.joml.Vector3d localCenter = subLevel1.logicalPose().transformPositionInverse(center);
            final BlockPos pos = new BlockPos(localCenter.x, localCenter.y, localCenter.z);

            if (!tameable.level.getBlockState(pos).isAir()) {
                return false;
            }
        }

        return original.call(instance, blockPos);
    }
}
