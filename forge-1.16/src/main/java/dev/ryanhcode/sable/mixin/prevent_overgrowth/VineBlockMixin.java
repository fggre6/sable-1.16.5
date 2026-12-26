package dev.ryanhcode.sable.mixin.prevent_overgrowth;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.VineBlock;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VineBlock.class)
public class VineBlockMixin {

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/server/ServerWorld;setBlock(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z"), require = 0)
    public boolean stopSpreadBeyondSubLevel(final ServerWorld level, final BlockPos spreadPos, final BlockState blockState, final int flags, final Operation<Boolean> original, @Local(argsOnly = true) final BlockPos vinePos) {
        final Object subLevelAccess = Sable.HELPER.getContaining(level, vinePos);
        if (subLevelAccess instanceof SubLevel) {
            final SubLevel subLevel = (SubLevel) subLevelAccess;
            if (!subLevel.getPlot().getBoundingBox().contains(spreadPos.getX(), spreadPos.getY(), spreadPos.getZ())) {
                return true;
            }
        }
        return original.call(level, spreadPos, blockState, flags);
    }
}