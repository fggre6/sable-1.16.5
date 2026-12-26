package dev.ryanhcode.sable.mixin.player_standup;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.16.5 equivalent of the upstream player_standup mixin:
 * {@code PlayerEntity.updatePlayerPose()} calls {@code canEnterPose(Pose)},
 * which checks {@code World.noCollision(entity, poseAABB.deflate(1.0E-7))}.
 * Extend that check with sub-level voxel collision boxes so a player cannot
 * stand up / enter a pose that would overlap a sub-level block.
 */
@Mixin(PlayerEntity.class)
public class PlayerMixin {

    @WrapOperation(
            method = "updatePlayerPose",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/PlayerEntity;canEnterPose(Lnet/minecraft/entity/Pose;)Z"
            )
    )
    private boolean sable$canEnterPoseWithSubLevels(final PlayerEntity instance, final Pose pose, final Operation<Boolean> original) {
        if (!original.call(instance, pose)) {
            return false;
        }

        // Mirrors Entity.getBoundingBoxForPose(pose).deflate(1.0E-7D)
        final EntitySize size = instance.getDimensionsForge(pose);
        final AxisAlignedBB aabb = size.makeBoundingBox(instance.getX(), instance.getY(), instance.getZ()).deflate(1.0E-7D);

        // canFallAtleastWithSubLevels returns non-null when there IS a collision,
        // meaning the player does NOT fit -> return false.
        return CanFallAtleastHelper.canFallAtleastWithSubLevels(instance.level, aabb) == null;
    }
}
