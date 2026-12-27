package dev.ryanhcode.sable.mixin.plot;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixin.loaded_chunk_debug.ClientChunkCacheStorageAccessor;
import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugChunkProviderAttachments;
import net.minecraft.client.multiplayer.ClientChunkProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.biome.BiomeContainer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Routes plot chunks (stored at far-away global coordinates) between SChunkDataPacket
 * and the client's {@link SubLevelContainer}, so sub-level chunks are not discarded by
 * the vanilla client chunk provider's view-range check.
 */
@Mixin(ClientChunkProvider.class)
public abstract class ClientChunkCacheMixin implements DebugChunkProviderAttachments {

    @Shadow @Final private ClientWorld level;
    @Shadow @Final private Chunk emptyChunk;

    @Inject(method = "getChunk(IILnet/minecraft/world/chunk/ChunkStatus;Z)Lnet/minecraft/world/chunk/Chunk;",
            at = @At("HEAD"), cancellable = true)
    private void sable$getPlotChunk(final int x, final int z, final ChunkStatus status, final boolean create,
                                    final CallbackInfoReturnable<Chunk> cir) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container != null && container.inBounds(x, z)) {
            final Chunk chunk = container.getChunk(new ChunkPos(x, z));
            cir.setReturnValue(chunk != null ? chunk : this.emptyChunk);
        }
    }

    @Inject(method = "drop(II)V", at = @At("HEAD"), cancellable = true)
    private void sable$keepPlotChunk(final int x, final int z, final CallbackInfo ci) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container != null && container.inBounds(x, z)) {
            ci.cancel();
        }
    }

    @Inject(method = "replaceWithPacketData(IILnet/minecraft/world/biome/BiomeContainer;Lnet/minecraft/network/PacketBuffer;Lnet/minecraft/nbt/CompoundNBT;IZ)Lnet/minecraft/world/chunk/Chunk;",
            at = @At("HEAD"), cancellable = true)
    private void sable$replacePlotChunk(final int x, final int z, final BiomeContainer biomes,
                                        final PacketBuffer buffer, final CompoundNBT heightmaps,
                                        final int availableSections, final boolean fullChunk,
                                        final CallbackInfoReturnable<Chunk> cir) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container == null || !container.inBounds(x, z)) {
            return;
        }

        final ChunkPos pos = new ChunkPos(x, z);
        Chunk chunk = container.getChunk(pos);
        if (chunk != null) {
            chunk.replaceWithPacketData(biomes, buffer, heightmaps, availableSections);
        } else {
            if (biomes == null) {
                cir.setReturnValue(null);
                return;
            }
            chunk = new Chunk(this.level, pos, biomes);
            chunk.replaceWithPacketData(biomes, buffer, heightmaps, availableSections);
            container.newPopulatedChunk(pos, chunk);
        }
        this.level.onChunkLoaded(x, z);
        this.level.getChunkSource().getLightEngine().enableLightSources(pos, true);
        cir.setReturnValue(chunk);
    }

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
