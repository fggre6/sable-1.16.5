package dev.ryanhcode.sable.sublevel.plot;

import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.lighting.WorldLightManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A chunk holder for chunks that live inside a {@link LevelPlot}.
 * 
 * TODO: Phase 2 - restore full ChunkHolder inheritance when chunk system is ready
 * Currently a simplified POJO version for skeleton compilation.
 */
public class PlotChunkHolder {
    private final Chunk chunk;
    private final ChunkPos pos;

    private @Nullable BoundingBox3i boundingBox;

    /**
     * Creates a new plot chunk holder with a level & chunk position.
     * Builds a bounding box for the chunk if non-empty.
     */
    public PlotChunkHolder(final Chunk chunk, final ChunkPos pos, final WorldLightManager lightEngine) {
        if (chunk == null) {
            throw new IllegalStateException("Chunk not found in plot container");
        }

        this.chunk = chunk;
        this.pos = pos;

        if (!this.chunk.isEmpty()) {
            this.buildBoundingBox();
        }
    }

    /**
     * Creates a new plot chunk holder with a level & chunk position.
     */
    public static PlotChunkHolder create(final World level, final ChunkPos pos, final WorldLightManager lightEngine, final Chunk chunk) {
        return new PlotChunkHolder(chunk, pos, lightEngine);
    }

    public ChunkPos getPos() {
        return this.pos;
    }

    /**
     * Rebuilds the bounding box of this chunk holder by scanning all blocks.
     * Called after blocks are moved into the plot (e.g. during assembly) to
     * ensure the bounding box reflects the current chunk contents.
     */
    public void rebuildBoundingBox() {
        this.buildBoundingBox();
    }

    /**
     * Builds the bounding box of this chunk holder.
     * TODO: avoid bulk scans like this
     */
    protected void buildBoundingBox() {
        this.boundingBox = null;

        final ChunkSection[] sections = this.chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            final ChunkSection section = sections[i];
            final int sectionMinY = i << 4;

            // TODO: 1.16.5 - ChunkSection.isEmpty() vs hasOnlyAir()
            if (section != null && !section.isEmpty()) {
                // the section has blocks. lets find them
                for (int x = 0; x < 16; x++) {
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            if (!section.getBlockState(x, y, z).isAir()) {
                                if (this.boundingBox == null) {
                                    this.boundingBox = new BoundingBox3i(x, y + sectionMinY, z, x, y + sectionMinY, z);
                                } else {
                                    this.boundingBox = this.boundingBox.expandTo(x, y + sectionMinY, z, this.boundingBox);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Handles a block change to update bounding box and collision data
     */
    public void handleBlockChange(final int x, final int y, final int z, final BlockState oldState, final BlockState newState) {
        if (this.chunk.getLevel().isClientSide) return;
        if (oldState.isAir() && !newState.isAir()) {
            // block placed, expand or create bounding box
            if (this.boundingBox == null) {
                this.boundingBox = new BoundingBox3i(x, y, z, x, y, z);
            } else {
                this.boundingBox = this.boundingBox.expandTo(x, y, z, this.boundingBox);
            }
        } else if (!oldState.isAir() && newState.isAir()) {
            // block removed, shrink or remove bounding box
            if (this.boundingBox != null) {
                if (
                        this.boundingBox.minX == x ||
                                this.boundingBox.maxX == x ||
                                this.boundingBox.minY == y ||
                                this.boundingBox.maxY == y ||
                                this.boundingBox.minZ == z ||
                                this.boundingBox.maxZ == z
                ) {
                    // TODO: do a more optimized contraction
                    this.buildBoundingBox();
                }
            }
        }
    }

    public void blockChanged(final BlockPos blockPos) {
        // TODO: Phase 2 - restore proper block change handling
    }

    public Chunk getChunk() {
        return this.chunk;
    }

    /**
     * @return the bounding box of this chunk holder
     */
    public BoundingBox3ic getBoundingBox() {
        return this.boundingBox;
    }

    public @NotNull Chunk getTickingChunk() {
        return this.chunk;
    }
}
