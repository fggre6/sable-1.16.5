package dev.ryanhcode.sable.platform;

import net.minecraft.world.chunk.Chunk;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public interface SableChunkEventPlatform {
    SableChunkEventPlatform INSTANCE = SablePlatformUtil.load(SableChunkEventPlatform.class);

    void onClientChunkPacketReplaced(final Chunk chunk);

    void onOldChunkInvalid(final Chunk chunk);

    void onPlotChunkLoaded(final Chunk chunk);

}