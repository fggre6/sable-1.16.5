package dev.ryanhcode.sable.mixin.fluids_on_sub_levels;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FlowingFluid;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes fluids refuse to flow off the edge of sub-levels
 */
@Mixin(FlowingFluid.class)
public class FlowingFluidMixin {


    @Inject(at = @At("HEAD"), method = "canSpreadTo(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/Direction;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;Lnet/minecraft/fluid/FluidState;Lnet/minecraft/fluid/Fluid;)Z", cancellable = true)
    private void sable$canSpreadTo(final IBlockReader pLevel, final BlockPos pFromPos, final BlockState pFromBlockState, final Direction pDirection, final BlockPos pToPos, final BlockState pToBlockState, final FluidState pToFluidState, final Fluid pFluid, final CallbackInfoReturnable<Boolean> cir) {
        if (!(pLevel instanceof World)) {
            return;
        }

        final World level = (World) pLevel;
        final Object subLevelAccess = Sable.HELPER.getContaining(level, JOMLConversion.toJOML(Vector3d.atCenterOf(pToPos)));

        if (subLevelAccess instanceof SubLevel) {
            final SubLevel subLevel = (SubLevel) subLevelAccess;
            BlockPos mut = pToPos;
            boolean ableToFlow = false;

            while (subLevel.getPlot().getBoundingBox().contains(mut.getX(), mut.getY(), mut.getZ())) {
                mut = mut.below();

                if (mut.getY() < 0 || !pLevel.getBlockState(mut).isAir()) {
                    ableToFlow = true;
                    break;
                }
            }

            if (!ableToFlow) {
                cir.setReturnValue(false);
            }
        }
    }

}