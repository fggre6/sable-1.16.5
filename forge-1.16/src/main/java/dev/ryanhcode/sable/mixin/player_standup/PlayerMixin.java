package dev.ryanhcode.sable.mixin.player_standup;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerEntity.class)
public class PlayerMixin {

    @WrapOperation(
            method = "isInsideWall",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;noCollision(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;)Z"
            )
    )
    private boolean sable$noCollisionWithSubLevels(final World instance, final Entity entity, final AxisAlignedBB aabb, final Operation<Boolean> original) {
        if (!original.call(instance, entity, aabb)) {
            return false;
        }

        // If vanilla says no collision, also check sublevel blocks.
        // canFallAtleastWithSubLevels returns non-null when there IS a collision,
        // meaning the player does NOT fit - return false.
        return CanFallAtleastHelper.canFallAtleastWithSubLevels(instance, aabb) == null;
    }
}