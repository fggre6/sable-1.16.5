package dev.ryanhcode.sable.api.sublevel;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import it.unimi.dsi.fastutil.objects.*;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;

import java.util.*;

public abstract class SubLevelContainer {

    public static int DEFAULT_LOG_SIZE_LENGTH = 7;
    public static int DEFAULT_LOG_PLOT_SIZE = 7;

    public static final int DEFAULT_ORIGIN = 10000;

    protected final SubLevel[] subLevels;

    private final List<SubLevel> allSubLevels = new ReferenceArrayList<>();

    private final Map<UUID, SubLevel> subLevelsByUUID = new Object2ObjectOpenHashMap<>();

    private final BitSet occupancy;

    private final List<SubLevelObserver> observers = new ReferenceArrayList<>();

    private final World level;

    private final int logSideLength;

    private final int logPlotSize;

    private final int originX;

    private final int originZ;

    public static @Nullable SubLevelContainer getContainer(final World level) {
        if (level instanceof SubLevelContainerHolder) {
            final SubLevelContainerHolder holder = (SubLevelContainerHolder) level;
            return holder.sable$getPlotContainer();
        }
        return null;
    }

    public SubLevelContainer(final World level, final int logSideLength, final int logPlotSize, final int originX, final int originZ) {
        this.level = level;
        this.logSideLength = logSideLength;
        this.logPlotSize = logPlotSize;
        this.originX = originX;
        this.originZ = originZ;
        this.subLevels = new SubLevel[(1 << logSideLength) * (1 << logSideLength)];
        this.occupancy = new BitSet(this.subLevels.length);
    }

    public void tick() {
        this.allSubLevels.forEach(SubLevel::tick);
        this.processSubLevelRemovals();

        this.observers.forEach(observer -> observer.tick(this));
    }

    public void processSubLevelRemovals() {
        for (final SubLevel subLevel : this.allSubLevels) {
            // If the sub-level's mass tracker is invalid, destroy all blocks and mark it for removal
            if (subLevel instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel) {
                final dev.ryanhcode.sable.sublevel.ServerSubLevel serverSubLevel = (dev.ryanhcode.sable.sublevel.ServerSubLevel) subLevel;
                if (!serverSubLevel.isRemoved() && serverSubLevel.getMassTracker().isInvalid()) {
                    serverSubLevel.getPlot().destroyAllBlocks();
                    serverSubLevel.markRemoved();
                }
            }

            if (subLevel.isRemoved()) {
                final LevelPlot plot = subLevel.getPlot();
                final net.minecraft.util.math.ChunkPos plotPos = plot.plotPos;
                this.removeSubLevel(plotPos.x - this.originX, plotPos.z - this.originZ, SubLevelRemovalReason.REMOVED);
            }
        }
    }

    public void addObserver(final SubLevelObserver observer) {
        this.observers.add(observer);
    }

    private Vector2i getFirstEmptyPlot() {
        for (int x = 0; x < (1 << this.logSideLength); x++) {
            for (int z = 0; z < (1 << this.logSideLength); z++) {
                if (!this.occupancy.get(this.getIndex(x, z))) {
                    return new Vector2i(x, z);
                }
            }
        }
        return null;
    }

    @ApiStatus.Internal
    public int getIndex(final int x, final int z) {
        return x + (z << this.logSideLength);
    }

    public @Nullable SubLevel getSubLevel(final int x, final int z) {
        if (x < 0 || x >= (1 << this.logSideLength) || z < 0 || z >= (1 << this.logSideLength)) {
            return null;
        }

        return this.subLevels[this.getIndex(x, z)];
    }

    public SubLevel allocateNewSubLevel(final Pose3d pose) {
        final Vector2i firstEmptyPlot = this.getFirstEmptyPlot();

        if (firstEmptyPlot == null) {
            throw new IllegalStateException("No empty plots left in the plotgrid");
        }

        return this.allocateSubLevel(UUID.randomUUID(), firstEmptyPlot.x, firstEmptyPlot.y, pose);
    }

    public SubLevel allocateSubLevel(final UUID uuid, final int x, final int z, final Pose3d pose) {
        if (this.getSubLevel(x, z) != null) {
            throw new IllegalArgumentException("Plot already exists at " + x + ", " + z);
        }

        if (x < 0 || x >= (1 << this.logSideLength) || z < 0 || z >= (1 << this.logSideLength)) {
            throw new IllegalArgumentException("Plot coordinates out of bounds: " + x + ", " + z);
        }

        final SubLevel subLevel;

        subLevel = this.createSubLevel(x + this.originX, z + this.originZ, pose, uuid);
        subLevel.initializePlot(this, this.logPlotSize);

        final int index = this.getIndex(x, z);
        this.subLevels[index] = subLevel;
        this.getOccupancy().set(index);
        this.allSubLevels.add(subLevel);
        this.subLevelsByUUID.put(subLevel.getUniqueId(), subLevel);
        this.observers.forEach(observer -> observer.onSubLevelAdded(subLevel));

        return subLevel;
    }

    protected abstract SubLevel createSubLevel(int globalPlotX, int globalPlotZ, Pose3d pose, UUID uuid);

    public boolean inBounds(final int x, final int z) {
        final int plotX = (x >> this.logPlotSize) - this.originX;
        final int plotZ = (z >> this.logPlotSize) - this.originZ;

        final int sideLength = 1 << this.logSideLength;
        return (plotX >= 0 && plotX < sideLength && plotZ >= 0 && plotZ < sideLength);
    }

    public boolean inBounds(final org.joml.Vector3dc pos) {
        return this.inBounds((int)(pos.x()) >> 4, (int)(pos.z()) >> 4);
    }

    public List<? extends SubLevel> getAllSubLevels() {
        return this.allSubLevels;
    }

    public World getLevel() {
        return this.level;
    }

    public int getLogPlotSize() {
        return this.logPlotSize;
    }

    public int getLogSideLength() {
        return this.logSideLength;
    }

    public Vector2i getOrigin() {
        return new Vector2i(this.originX, this.originZ);
    }

    public void removeSubLevel(final int x, final int z) {
        this.removeSubLevel(x, z, SubLevelRemovalReason.REMOVED);
    }

    public void removeSubLevel(final int x, final int z, final SubLevelRemovalReason reason) {
        final SubLevel subLevel = this.getSubLevel(x, z);
        if (subLevel == null) {
            throw new IllegalStateException("No sub-level at " + x + ", " + z);
        }

        this.observers.forEach(observer -> observer.onSubLevelRemoved(subLevel, reason));
        subLevel.onRemove();

        final int index = this.getIndex(x, z);
        this.subLevels[index] = null;
        this.allSubLevels.remove(subLevel);
        this.subLevelsByUUID.remove(subLevel.getUniqueId());

        if (reason == SubLevelRemovalReason.REMOVED) {
            this.getOccupancy().clear(index);
        }
    }

    public int getLoadedCount() {
        return this.allSubLevels.size();
    }

    public Iterable<SubLevel> queryIntersecting(final BoundingBox3dc bounds) {
        return () -> new java.util.Iterator<SubLevel>() {
            private final Iterator<SubLevel> iterator = allSubLevels.iterator();
            private SubLevel next;

            @Override
            public boolean hasNext() {
                while (iterator.hasNext()) {
                    SubLevel candidate = iterator.next();
                    if (candidate.boundingBox().intersects(bounds)) {
                        next = candidate;
                        return true;
                    }
                }
                return false;
            }

            @Override
            public SubLevel next() {
                if (next == null && !hasNext()) {
                    throw new NoSuchElementException();
                }
                SubLevel result = next;
                next = null;
                return result;
            }
        };
    }

    public void removeSubLevel(final SubLevel subLevel) {
        this.removeSubLevel(subLevel, SubLevelRemovalReason.REMOVED);
    }

    public void removeSubLevel(final SubLevel subLevel, final SubLevelRemovalReason reason) {
        for (int x = 0; x < (1 << this.logSideLength); x++) {
            for (int z = 0; z < (1 << this.logSideLength); z++) {
                if (this.subLevels[this.getIndex(x, z)] == subLevel) {
                    this.removeSubLevel(x, z, reason);
                    return;
                }
            }
        }
        throw new IllegalStateException("Sub-level not found in container");
    }

    public @Nullable SubLevel getSubLevel(final UUID uuid) {
        return this.subLevelsByUUID.get(uuid);
    }

    @ApiStatus.Internal
    public BitSet getOccupancy() {
        return this.occupancy;
    }

    @ApiStatus.Internal
    public void freeLightingScene(final int lightingSceneId) {
    }

    public boolean inBounds(final ChunkPos chunkPos) {
        return this.inBounds(chunkPos.x, chunkPos.z);
    }

    public @Nullable LevelPlot getPlot(final ChunkPos chunkPos) {
        return this.getPlot(chunkPos.x, chunkPos.z);
    }

    /**
     * @return the plot chunk stored at a global chunk position, or null if none is loaded.
     */
    public @Nullable Chunk getChunk(final ChunkPos pos) {
        if (!this.inBounds(pos)) {
            return null;
        }
        final LevelPlot plot = this.getPlot(pos);
        if (plot == null) {
            return null;
        }
        return plot.getChunk(plot.toLocal(pos));
    }

    /**
     * Registers a chunk decoded from a network packet into the plot at the given global position.
     */
    public void newPopulatedChunk(final ChunkPos pos, final Chunk chunk) {
        if (!this.inBounds(pos)) {
            return;
        }
        final LevelPlot plot = this.getPlot(pos);
        if (plot == null) {
            Sable.LOGGER.error("Cannot add plot chunk at {} in nonexistent plot", pos);
            return;
        }
        final ChunkPos local = plot.toLocal(pos);
        if (plot.getChunkHolder(local) != null) {
            // Duplicate chunk packet: refresh bounding box in place instead of throwing.
            plot.rebuildAllChunkBoundingBoxes();
            return;
        }
        final PlotChunkHolder holder = PlotChunkHolder.create(chunk.getLevel(), pos, plot.getLightEngine(), chunk);
        plot.addChunkHolder(local, holder, false);
    }

    public @Nullable LevelPlot getPlot(final int chunkX, final int chunkZ) {
        if (!this.inBounds(chunkX, chunkZ)) {
            return null;
        }

        final int plotX = (chunkX >> this.logPlotSize) - this.originX;
        final int plotZ = (chunkZ >> this.logPlotSize) - this.originZ;

        final SubLevel subLevel = this.getSubLevel(plotX, plotZ);
        if (subLevel == null) {
            return null;
        }

        return subLevel.getPlot();
    }

    public List<ServerPlayerEntity> getPlayersTracking(final ChunkPos chunkPos) {
        final LevelPlot plot = this.getPlot(chunkPos);
        if (plot == null || !(plot.getSubLevel() instanceof dev.ryanhcode.sable.sublevel.ServerSubLevel)) {
            return Collections.emptyList();
        }

        final dev.ryanhcode.sable.sublevel.ServerSubLevel serverSubLevel =
                (dev.ryanhcode.sable.sublevel.ServerSubLevel) plot.getSubLevel();
        final Collection<UUID> trackingPlayers = serverSubLevel.getTrackingPlayers();
        if (trackingPlayers.isEmpty()) {
            return Collections.emptyList();
        }

        final ObjectList<ServerPlayerEntity> players = new ObjectArrayList<>(trackingPlayers.size());
        final net.minecraft.server.management.PlayerList playerList = this.level.getServer().getPlayerList();

        for (final UUID uuid : trackingPlayers) {
            final ServerPlayerEntity player = playerList.getPlayer(uuid);
            if (player != null) {
                players.add(player);
            }
        }

        return ObjectLists.unmodifiable(players);
    }
}
