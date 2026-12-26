package dev.ryanhcode.sable.util;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.world.IBlockReader;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.fluid.FluidState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Speeds up block/fluid state, chunk, and level access with caching and raw access.
 */
public class LevelAccelerator implements IBlockReader {
    public static final boolean USE_CACHE_MAP = false;

    private final World level;
    private long cachedChunkPos = 0L;
    private Chunk cachedChunkObj = null;
    private final int minBuildHeight;
    private final int minSection;
    private final int maxBuildHeight;
    private final Long2ObjectMap<Chunk> cachedLevelChunks = new Long2ObjectOpenHashMap<>();

    public LevelAccelerator(final World level) {
        this.level = level;
        this.minBuildHeight = 0;
        this.maxBuildHeight = 256;
        this.minSection = 0;
    }

    public void clearCache() {
        this.cachedLevelChunks.clear();
        this.cachedChunkObj = null;
        this.cachedChunkPos = 0L;
    }

    public void setBlockFast(final BlockPos blockPos, final BlockState blockState) {
        final Chunk chunk = this.getChunk(blockPos);
        final BlockState blockState2 = chunk.setBlockState(blockPos, blockState, false);
        if (blockState2 == null) {
            return;
        }

        this.level.sendBlockUpdated(blockPos, blockState2, blockState, 3);
    }

    @Override
    public @Nullable TileEntity getBlockEntity(final BlockPos blockPos) {
        return this.level.getBlockEntity(blockPos);
    }

    @Override
    public BlockState getBlockState(final BlockPos pos) {
        final Chunk chunk = this.getChunk(pos);
        return this.getBlockState(chunk, pos);
    }

    /**
     * Gets the blockstate at a position in a chunk given that the chunk is already known.
     *
     * @param chunk The chunk to get the blockstate from
     * @param pos   The position to get the blockstate from
     * @return The blockstate at the position
     */
    public BlockState getBlockState(final Chunk chunk, final BlockPos pos) {
        if (pos.getY() < this.minBuildHeight || pos.getY() >= this.maxBuildHeight) {
            return Blocks.AIR.defaultBlockState();
        }

        final ChunkSection[] sections = chunk.getSections();
        final int sectionIndex = (pos.getY() >> 4) - this.minSection;
        if (sectionIndex < 0 || sectionIndex >= sections.length) {
            return Blocks.AIR.defaultBlockState();
        }
        final ChunkSection section = sections[sectionIndex];
        if (section == null) {
            return Blocks.AIR.defaultBlockState();
        }
        return section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }

    @Override
    public FluidState getFluidState(final BlockPos pos) {
        final Chunk chunk = this.getChunk(pos);

        return chunk.getFluidState(pos);
    }

    public Chunk getChunk(final BlockPos pos) {
        return this.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public Chunk getChunk(final int chunkX, final int chunkZ) {
        final long pos = ChunkPos.asLong(chunkX, chunkZ);

        if (pos == this.cachedChunkPos && this.cachedChunkObj != null) {
            return this.cachedChunkObj;
        }

        final Chunk chunk;

        if (USE_CACHE_MAP) {
            chunk = this.cachedLevelChunks.computeIfAbsent(pos, x -> this.grabChunkFast(chunkX, chunkZ, pos));
        } else {
            chunk = this.grabChunkFast(chunkX, chunkZ, pos);
        }

        this.cachedChunkObj = chunk;
        this.cachedChunkPos = pos;

        return chunk;
    }

    private @NotNull Chunk grabChunkFast(final int chunkX, final int chunkZ, final long pos) {
        return this.level.getChunk(chunkX, chunkZ);
    }

    public boolean isOutsideBuildHeight(final Vector3i pos) {
        return pos.getY() < this.minBuildHeight || pos.getY() >= this.maxBuildHeight;
    }

    public int getHeight() {
        return this.level.getHeight();
    }

    public int getMinBuildHeight() {
        return this.minBuildHeight;
    }
}