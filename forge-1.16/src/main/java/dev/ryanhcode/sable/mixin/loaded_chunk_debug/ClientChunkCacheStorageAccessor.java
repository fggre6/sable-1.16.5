package dev.ryanhcode.sable.mixin.loaded_chunk_debug;

import net.minecraft.client.multiplayer.ClientChunkProvider;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.concurrent.atomic.AtomicReferenceArray;

@Mixin(ClientChunkProvider.ChunkArray.class)
public interface ClientChunkCacheStorageAccessor {

    @Accessor
    AtomicReferenceArray<Chunk> getChunks();
}