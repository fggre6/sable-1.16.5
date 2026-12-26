package dev.ryanhcode.sable.sublevel.render;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.Chunk;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * ThreadLocal context for redirecting chunk access during sub-level render section compilation.
 * When set, World.getChunk() will check this context and return the plot's chunk if available.
 */
public final class SubLevelRenderContext {

    private static final ThreadLocal<LevelPlot> CURRENT_PLOT = new ThreadLocal<>();
    private static final AtomicInteger setCount = new AtomicInteger();
    private static final AtomicInteger redirectHits = new AtomicInteger();
    private static final AtomicInteger redirectMisses = new AtomicInteger();
    private static final AtomicLong lastLog = new AtomicLong(0);

    public static void setPlot(LevelPlot plot) {
        CURRENT_PLOT.set(plot);
        final int c = setCount.incrementAndGet();
        final long now = System.currentTimeMillis();
        if (now - lastLog.get() > 3000) {
            lastLog.set(now);
            Sable.LOGGER.info("[DEBUG-CTX-SET] setCount={}, plotPos=({}, {})",
                    c, plot.plotPos.x, plot.plotPos.z);
        }
    }

    public static void clear() {
        CURRENT_PLOT.remove();
    }

    public static LevelPlot getPlot() {
        return CURRENT_PLOT.get();
    }

    /**
     * Called by WorldMixin to redirect chunk access during sub-level compilation.
     * Returns the plot's chunk at the given global chunk coordinates, or null if not in a plot.
     */
    public static Chunk getPlotChunk(int chunkX, int chunkZ) {
        final LevelPlot plot = CURRENT_PLOT.get();
        if (plot == null) {
            return null;
        }
        final ChunkPos local = plot.toLocal(new ChunkPos(chunkX, chunkZ));
        final Chunk c = plot.getChunk(local);
        if (c != null) {
            redirectHits.incrementAndGet();
        } else {
            redirectMisses.incrementAndGet();
        }
        final long now = System.currentTimeMillis();
        if (now - lastLog.get() > 3000) {
            lastLog.set(now);
            Sable.LOGGER.info("[DEBUG-CTX-GET] plot=({}, {}), reqGlobalChunk=({}, {}), local=({}, {}), result={}, totalHits={}, totalMisses={}",
                    plot.plotPos.x, plot.plotPos.z,
                    chunkX, chunkZ,
                    local.x, local.z,
                    c != null ? "HIT" : "MISS",
                    redirectHits.get(), redirectMisses.get());
        }
        return c;
    }
}

