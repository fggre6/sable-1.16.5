package dev.ryanhcode.sable.mixin.plot;

import dev.ryanhcode.sable.mixin.loaded_chunk_debug.ClientChunkCacheStorageAccessor;
import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugChunkProviderAttachments;
import net.minecraft.client.multiplayer.ClientChunkProvider;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * 1.16.5 safe degradation:
 * Upstream injected {@code ClientChunkProvider#getChunk/#drop/#replaceBiomes/#replaceWithPacketData}
 * using 1.19+ signatures and {@code SubLevelContainer#getChunk/newPopulatedChunk}, which do not
 * exist in this 1.16.5 port. Only the {@code sable$loadedChunks()} attachment used by the loaded
 * chunk debug renderer is preserved; plot-based client chunk interception is not portable without
 * rewriting {@code SubLevelContainer} (out of scope).
 */
@Mixin(ClientChunkProvider.class)
public abstract class ClientChunkCacheMixin implements DebugChunkProviderAttachments {

    @Override
    public Collection<Chunk> sable$loadedChunks() {
        try {
            final Field storageField = ClientChunkProvider.class.getDeclaredField("storage");
            storageField.setAccessible(true);
            final Object storage = storageField.get(this);
            if (storage instanceof ClientChunkCacheStorageAccessor) {
                final AtomicReferenceArray<Chunk> chunks = ((ClientChunkCacheStorageAccessor) storage).getChunks();
                final List<Chunk> loaded = new ArrayList<>();
                for (int i = 0; i < chunks.length(); i++) {
                    final Chunk chunk = chunks.get(i);
                    if (chunk != null) {
                        loaded.add(chunk);
                    }
                }
                return loaded;
            }
        } catch (final ReflectiveOperationException ignored) {
        }
        return Collections.emptyList();
    }
}
