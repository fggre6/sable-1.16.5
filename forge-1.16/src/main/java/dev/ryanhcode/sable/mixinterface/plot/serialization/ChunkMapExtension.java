package dev.ryanhcode.sable.mixinterface.plot.serialization;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.server.ChunkHolder;
import net.minecraft.world.server.ServerWorld;
import org.jetbrains.annotations.Nullable;

/**
 * Runtime interface mixed into {@link net.minecraft.world.server.ChunkManager} by {@link ChunkMapMixin}
 * so other mixins can access the level and forward chunk status changes.
 */
public interface ChunkMapExtension {
    ServerWorld sable$getLevel();

    void sable$onFullChunkStatusChange(ChunkPos chunkPos, ChunkHolder.LocationType fullStatus);

    @Nullable
    ChunkHolder sable$getVisibleChunk(long chunkPos);
}
