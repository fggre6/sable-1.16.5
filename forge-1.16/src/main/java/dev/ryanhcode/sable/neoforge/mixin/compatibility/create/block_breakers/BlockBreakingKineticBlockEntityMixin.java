package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.block_breakers;

import com.simibubi.create.content.kinetics.base.BlockBreakingKineticBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.block_breakers.SubLevelBlockBreakingUtility;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes blocks such as drills and saws work between sublevels and the main level
 */
@Mixin(BlockBreakingKineticBlockEntity.class)
public abstract class BlockBreakingKineticBlockEntityMixin extends TileEntity {

	public BlockBreakingKineticBlockEntityMixin(final TileEntityType<?> pType, final BlockPos pPos, final BlockState pBlockState) {
		super(pType, pPos, pBlockState);
	}

	@Shadow
	public abstract boolean canBreak(BlockState stateToBreak, float blockHardness);

	@Redirect(remap = false, method = "tick", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/base/BlockBreakingKineticBlockEntity;getBreakingPos()Lnet/minecraft/core/BlockPos;"))
	private BlockPos sable$preGetBlockToBreak(final BlockBreakingKineticBlockEntity be) {
		assert this.level != null;

		final BlockPos breakingPos = this.getBlockPos().relative(this.getBlockState().getValue(BlockStateProperties.FACING));
		final BlockState originalStateToBreak = this.level.getBlockState(breakingPos);

		if (!this.canBreak(originalStateToBreak, originalStateToBreak.getDestroySpeed(this.level, breakingPos))) {
			return SubLevelBlockBreakingUtility.findBreakingPos((pos, state) -> this.canBreak(state, state.getDestroySpeed(this.level, pos)),
					Sable.HELPER.getContaining(this),
					this.getLevel(),
					Vector3d.atLowerCornerOf(this.getBlockState().getValue(SawBlock.FACING).getNormal()),
					this.getBlockPos().getCenter(),
					breakingPos);
		} else {
			return breakingPos;
		}
	}
}