package dev.ryanhcode.sable.mixin.loaded_chunk_debug;

import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicReferenceArray;

// 1.16.5: ClientChunkProvider$ChunkArray is package-private, so reference it by name.
@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkProvider$ChunkArray")
public interface ClientChunkCacheStorageAccessor {

    @Accessor("chunks")
    AtomicReferenceArray<Chunk> getChunks();
}
