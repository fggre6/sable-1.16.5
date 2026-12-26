package dev.ryanhcode.sable.mixin.entity.sublevels_block_sky;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.mixinhelpers.entity.sublevels_block_sky.SubLevelsBlockSkyMixinHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.goal.FleeSunGoal;
import net.minecraft.pathfinding.GroundPathNavigator;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({MobEntity.class, FleeSunGoal.class, GroundPathNavigator.class})
public class SubLevelsBlockSkyMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;canSeeSky(Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean sable$subLevelsBlockSky(final World instance, final BlockPos pos, final Operation<Boolean> original) {
        final boolean canSeeOriginal = original.call(instance, pos);

        if (canSeeOriginal && pos.getY() < instance.getMaxBuildHeight()) {
            //I can't think of a better way to approach this right now... --cyvack
            if (SubLevelsBlockSkyMixinHelper.checkSkyWithSublevels(instance, pos)) {
                return false;
            }
        }

        return canSeeOriginal;
    }
}
