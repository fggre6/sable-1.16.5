package dev.ryanhcode.sable.api.block;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BlockState;

public interface BlockSubLevelAssemblyListener {

    default void beforeMove(final ServerWorld originLevel, final ServerWorld resultingLevel, final BlockState newState, final BlockPos oldPos, final BlockPos newPos) {
    }

    void afterMove(ServerWorld originLevel, ServerWorld resultingLevel, BlockState newState, BlockPos oldPos, BlockPos newPos);

}
