package dev.ryanhcode.sable.mixinterface.loaded_chunk_debug;

import net.minecraft.world.chunk.Chunk;
import java.util.Collection;

public interface DebugChunkProviderAttachments {

    Collection<Chunk> sable$loadedChunks();
}