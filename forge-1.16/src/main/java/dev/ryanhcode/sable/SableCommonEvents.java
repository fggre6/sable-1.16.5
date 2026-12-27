package dev.ryanhcode.sable;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.server.ServerWorld;

/**
 * Common events either dispatched to from mixins for hotswapping convenience, or dispatched to from platform-specific events
 */
public class SableCommonEvents {
    /**
     * Handles a change in blockstate in a chunk at global position x, y, z.
     * Only called server-side.
     * <p>
     * 1.16.5: keeps the plot's chunk/local bounding boxes in sync with block placement so
     * {@link dev.ryanhcode.sable.sublevel.SubLevel#updateBoundingBox()} produces real bounds
     * instead of {@link dev.ryanhcode.sable.companion.math.BoundingBox3i#EMPTY}, which would
     * otherwise yield an extreme Y range and cause the sub-level to be removed on the first tick.
     */
    public static void handleBlockChange(final ServerWorld level, final Chunk chunk, final int x, final int y, final int z, final BlockState oldState, final BlockState newState) {
        if (oldState == newState) {
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }

        final ChunkPos chunkPos = chunk.getPos();
        final LevelPlot plot = container.getPlot(chunkPos);
        if (plot == null) {
            // 1.16.5: main-world block changes must still sync to Rapier's global octree
            // (matches 1.21 SableCommonEvents where physicsSystem().handleBlockChange runs
            // unconditionally). Otherwise terrain edits don't affect sub-level collisions.
            final int sectionY = SectionPos.blockToSectionCoord(y);
            final SectionPos sectionPos = SectionPos.of(chunkPos, sectionY);
            final ChunkSection[] sections = chunk.getSections();
            final ChunkSection section = sectionY >= 0 && sectionY < sections.length ? sections[sectionY] : null;
            ((ServerSubLevelContainer) container).physicsSystem().handleBlockChange(
                    sectionPos, section, x & 15, y & 15, z & 15, oldState, newState);
            return;
        }

        final PlotChunkHolder plotChunk = plot.getChunkHolder(plot.toLocal(chunkPos));
        if (plotChunk == null) {
            return;
        }

        final int localX = x & 15;
        final int localZ = z & 15;
        final BlockPos blockPos = new BlockPos(x, y, z);

        plotChunk.handleBlockChange(localX, y, localZ, oldState, newState);
        plot.updateBoundingBox();
        plot.expandIfNecessary(blockPos);

        // Update the physics mass tracker for this block change. Without this, a freshly
        // spawned sub-level keeps mass 0 (built at onSubLevelAdded before any blocks existed)
        // and processSubLevelRemovals() destroys it on the very first tick.
        final ServerSubLevelContainer serverContainer = (ServerSubLevelContainer) container;
        final int sectionY = SectionPos.blockToSectionCoord(y);
        final SectionPos sectionPos = SectionPos.of(chunkPos, sectionY);
        final ChunkSection section = chunk.getSections()[sectionY];
        serverContainer.physicsSystem().handleBlockChange(
                sectionPos, section, localX, y & 15, localZ, oldState, newState);
    }
}
