package dev.ryanhcode.sable;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.server.ServerWorld;

/**
 * Common events either dispatched to from mixins for hotswapping convenience, or dispatched to from platform-specific events
 */
public class SableCommonEvents {
    /**
     * Handles a change in blockstate in a chunk at chunk-relative position x, y, z.
     * Only called server-side.
     */
    public static void handleBlockChange(final ServerWorld level, final Chunk chunk, final int x, final int y, final int z, final BlockState oldState, final BlockState newState) {
    }
}
