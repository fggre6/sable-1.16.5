package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.chain_conveyor;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlock;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ChainConveyorBlock.class)
public class ChainConveyorBlockMixin implements BlockSubLevelAssemblyListener {

    @Override
    public void beforeMove(final ServerWorld originLevel, final ServerWorld resultingLevel, final BlockState newState, final BlockPos oldPos, final BlockPos newPos) {
        if (originLevel.getBlockEntity(oldPos) instanceof ChainConveyorBlockEntity) {
            final ChainConveyorBlockEntity be = (ChainConveyorBlockEntity) originLevel.getBlockEntity(oldPos);
            // This tells all connected conveyors to re-check and detach if necessary next tick
            be.notifyConnectedToValidate();
        }
    }

    @Override
    public void afterMove(final ServerWorld originLevel, final ServerWorld resultingLevel, final BlockState newState, final BlockPos oldPos, final BlockPos newPos) {
        if (resultingLevel.getBlockEntity(newPos) instanceof ChainConveyorBlockEntity) {
            final ChainConveyorBlockEntity be = (ChainConveyorBlockEntity) resultingLevel.getBlockEntity(newPos);
            be.checkInvalid = true;
        }
    }
}