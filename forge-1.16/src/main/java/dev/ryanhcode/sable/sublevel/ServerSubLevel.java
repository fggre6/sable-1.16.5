package dev.ryanhcode.sable.sublevel;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.SableConfig;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.physics.mass.MergedMassTracker;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundChangeSubLevelNamePacket;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import foundry.veil.api.network.VeilPacketManager;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.*;

/**
 * A sub-level in a {@link ServerWorld}
 */
public class ServerSubLevel extends SubLevel implements PhysicsPipelineBody {

    /**
     * The latest linear velocity of this sub-level
     */
    @ApiStatus.Internal
    public final Vector3d latestLinearVelocity = new Vector3d();

    /**
     * The latest angular velocity of this sub-level
     */
    @ApiStatus.Internal
    public final Vector3d latestAngularVelocity = new Vector3d();

    /**
     * All players currently tracking this sub-level
     */
    private final Set<UUID> trackingPlayers = new ObjectOpenHashSet<>();

    /**
     * The last pose sent out to players
     */
    private final Pose3d lastNetworkedPose = new Pose3d();

    /**
     * The last plot bounding box sent out to players
     */
    private final BoundingBox3i lastNetworkedBoundingBox = new BoundingBox3i();

    /**
     * The runtime ID of this sub-level
     */
    private final int runtimeId;

    /**
     * The merged mass tracker for this sub-level (including merged masses from subcontraptions)
     */
    private MergedMassTracker massTracker;
    /**
     * The last stopped status sent out to players (if the sub-level is standing still)
     */
    private boolean lastNetworkedStopped = false;
    /**
     * The sub-level that this was split from, if any.
     */
    @Nullable
    private UUID splitFromSubLevel = null;
    /**
     * The original pose of the sub-level before it was projected out of the containing sub-level.
     */
    @Nullable
    private Pose3d splitFromPose = null;
    /**
     * The last place this sub-level was saved to
     */
    @ApiStatus.Internal
    private GlobalSavedSubLevelPointer lastSerializationPointer = null;
    /**
     * The user data tag, if any exists.
     * This tag will be serialized &amp; stored with the sub-level
     */
    @Nullable
    private CompoundNBT userDataTag;

    /**
     * Creates a new sub-level with the given parent level and pose.
     *
     * @param level the parent level
     * @param plotX the global plot x coordinate
     * @param plotY the global plot y coordinate
     * @param pose  the initialization pose of the sub-level
     */
    public ServerSubLevel(final ServerWorld level, final int plotX, final int plotY, final Pose3d pose) {
        super(level, plotX, plotY, pose);

        final SubLevelPhysicsSystem physicsSystem = SubLevelPhysicsSystem.get(level);

        assert physicsSystem != null;
        this.runtimeId = physicsSystem.getNextRuntimeID();
    }

    /**
     * @return all uuids of players currently tracking this sub-level
     */
    public Collection<UUID> getTrackingPlayers() {
        return this.trackingPlayers;
    }

    /**
     * @return packet sink for all players currently tracking this sub-level
     */
    public VeilPacketManager.PacketSink playerSink() {
        return packet -> {
            final VeilPacketManager packetManager = VeilPacketManager.server();
            if (packetManager == null) {
                return;
            }
            for (final UUID uuid : this.trackingPlayers) {
                final ServerPlayerEntity player = (ServerPlayerEntity) this.getLevel().getPlayerByUUID(uuid);
                if (player instanceof ServerPlayerEntity) {
                    packetManager.sendToPlayer(player, packet);
                }
            }
        };
    }

    /**
     * @return the last pose sent out to players
     */
    public Pose3d lastNetworkedPose() {
        return this.lastNetworkedPose;
    }

    /**
     * @return the last plot bounding box sent out to players
     */
    public BoundingBox3i lastNetworkedBoundingBox() {
        return this.lastNetworkedBoundingBox;
    }

    /**
     * The unique runtime ID of this sub-level
     *
     * @return the runtime ID
     */
    @Override
    public int getRuntimeId() {
        return this.runtimeId;
    }

    /**
     * Creates the plot for this sub-level.
     *
     * @param plotContainer the parent plot container of this sub-level
     * @param plotX         the global plot x coordinate
     * @param plotY         the global plot y coordinate
     * @param logPlotSize   the log_2 of the side length of a plot, in chunks
     * @return a new {@link LevelPlot} instance for this sub-level
     */
    @Override
    protected LevelPlot createPlot(final SubLevelContainer plotContainer, final int plotX, final int plotY, final int logPlotSize) {
        return new ServerLevelPlot(plotContainer, plotX, plotY, plotContainer.getLogPlotSize(), this);
    }

    @Override
    @ApiStatus.Internal
    public void onPlotBoundsChanged() {
        final BoundingBox3ic bounds = this.getPlot().getBoundingBox();

        if (bounds == BoundingBox3i.EMPTY || bounds.volume() <= 0) {
            this.markRemoved();
        }
    }

    /**
     * Ticks this sub-level, updating the global bounding box and components.
     */
    @Override
    @ApiStatus.Internal
    public void tick() {
        super.tick();
        this.updateBoundingBox();

        final BoundingBox3dc bounds = this.boundingBox();

        if (!this.isRemoved() && (bounds.minY() < SableConfig.SUB_LEVEL_REMOVE_MIN.get() || bounds.maxY() > SableConfig.SUB_LEVEL_REMOVE_MAX.get())) {
            Sable.LOGGER.info("Sub-level {} has an extreme Y coordinate range, removing", this);
            this.markRemoved();
            return;
        }

        // TODO: restore when heat map is ready
        // if (SableConfig.SUB_LEVEL_SPLITTING.getAsBoolean()) {
        //     this.heatMapManager.tick();
        // }
    }

    /**
     * @return the last stopped status sent out to players
     */
    @ApiStatus.Internal
    public boolean getLastNetworkedStopped() {
        return this.lastNetworkedStopped;
    }

    /**
     * Sets the last stopped status sent out to players
     *
     * @param stopped the last stopped status
     */
    @ApiStatus.Internal
    public void setLastNetworkedStopped(final boolean stopped) {
        this.lastNetworkedStopped = stopped;
    }

    /**
     * Updates &amp; merges the mass trackers for this sub-level.
     * Called before physics ticking, before the physics tick event is dispatched,
     * and before {@link ServerSubLevel#prePhysicsTick(SubLevelPhysicsSystem, RigidBodyHandle, double)}.
     */
    @ApiStatus.Internal
    public void updateMergedMassData(final float partialPhysicsTick) {
        if (this.massTracker != null) {
            this.massTracker.update(partialPhysicsTick);
        }
    }

    @ApiStatus.Internal
    public void prePhysicsTickBegin() {
    }

    public void applyQueuedForces(final SubLevelPhysicsSystem physicsSystem, final dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle handle, final double timeStep) {
    }

    @ApiStatus.Internal
    public void prePhysicsTick(final SubLevelPhysicsSystem physicsSystem, final dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle handle, final double timeStep) {
    }

    /**
     * Deletes all entities inside the plot
     */
    public void deleteAllEntities() {
        this.getPlot().kickAllEntities();
    }

    @Override
    public void setName(@Nullable final String name) {
        if (!Objects.equals(name, this.getName())) {
            this.playerSink().sendPacket(new ClientboundChangeSubLevelNamePacket(this.getUniqueId(), name));
        }

        super.setName(name);
    }

    /**
     * Sets that this sub-level was split from another sub-level,
     * and that this should be conveyed to the client for snapshot interpolation to
     * maintain smoothness
     *
     * @param containingSubLevel the sub-level that this was split from
     * @param originalPose       the original pose of the sub-level before it was projected out of the containing sub-level
     */
    public void setSplitFrom(final ServerSubLevel containingSubLevel, final Pose3d originalPose) {
        this.splitFromSubLevel = containingSubLevel.getUniqueId();
        this.splitFromPose = originalPose;
    }

    /**
     * Gets the sub-level that this was split from, if any.
     */
    @Nullable
    public UUID getSplitFromSubLevel() {
        return this.splitFromSubLevel;
    }

    /**
     * Gets the original pose of the sub-level before it was projected out of the containing sub-level.
     */
    @Nullable
    public Pose3d getSplitFromPose() {
        return this.splitFromPose;
    }

    /**
     * Clears the split from sub-level and original pose.
     */
    public void clearSplitFrom() {
        this.splitFromSubLevel = null;
        this.splitFromPose = null;
    }

    /**
     * @return the parent level of this sub-level
     */
    @Override
    public ServerWorld getLevel() {
        return (ServerWorld) super.getLevel();
    }

    /**
     * @return the plot containing the contents of this sub-level
     */
    @Override
    public ServerLevelPlot getPlot() {
        return (ServerLevelPlot) super.getPlot();
    }

    /**
     * The mass &amp; inertia tracker for this sub-level
     */
    @Override
    public MassData getMassTracker() {
        return this.massTracker;
    }

    @ApiStatus.Internal
    public void buildMassTracker() {
        final ServerLevelPlot plot = this.getPlot();
        final Collection<PlotChunkHolder> loadedChunks = plot.getLoadedChunks();

        final BoundingBox3ic plotBounds = plot.getBoundingBox();

        if (loadedChunks.isEmpty()) {
            final MassTracker emptyTracker = new MassTracker();
            this.massTracker = new MergedMassTracker(this, emptyTracker);
            return;
        }

        final Chunk[] chunkArray = loadedChunks.stream()
                .map(PlotChunkHolder::getChunk)
                .toArray(Chunk[]::new);
        final ChunkPos[] chunkPositions = loadedChunks.stream()
                .map(PlotChunkHolder::getPos)
                .toArray(ChunkPos[]::new);

        final IBlockReader plotBlockReader = new IBlockReader() {
            @Override
            public BlockState getBlockState(final BlockPos pos) {
                final ChunkPos cp = new ChunkPos(pos);
                for (int i = 0; i < chunkPositions.length; i++) {
                    if (chunkPositions[i].equals(cp)) {
                        return chunkArray[i].getBlockState(pos);
                    }
                }
                return Blocks.AIR.defaultBlockState();
            }

            @Override
            public FluidState getFluidState(final BlockPos pos) {
                return net.minecraft.fluid.Fluids.EMPTY.defaultFluidState();
            }

            @Override
            public net.minecraft.tileentity.TileEntity getBlockEntity(final BlockPos pos) {
                final ChunkPos cp = new ChunkPos(pos);
                for (int i = 0; i < chunkPositions.length; i++) {
                    if (chunkPositions[i].equals(cp)) {
                        return chunkArray[i].getBlockEntity(pos);
                    }
                }
                return null;
            }
        };

        final MassTracker internalTracker = MassTracker.build(plotBlockReader, plotBounds);
        this.massTracker = new MergedMassTracker(this, internalTracker);
    }

    /**
     * @return the mass tracker for just the sub-level, not including merged masses
     */
    public MassTracker getSelfMassTracker() {
        return this.massTracker.getSelfMassTracker();
    }

    /**
     * @return the last place this sub-level was saved
     */
    @ApiStatus.Internal
    public GlobalSavedSubLevelPointer getLastSerializationPointer() {
        return this.lastSerializationPointer;
    }

    /**
     * Sets the last place this sub-level was saved to.
     *
     * @param lastSerializationPointer the pointer to the last serialization location
     */
    @ApiStatus.Internal
    public void setLastSerializationPointer(final GlobalSavedSubLevelPointer lastSerializationPointer) {
        this.lastSerializationPointer = lastSerializationPointer;
    }

    /**
     * @return the user-data compound tag if any exists, which is saved and serialized with this sub-level
     */
    public @Nullable CompoundNBT getUserDataTag() {
        return this.userDataTag;
    }

    /**
     * Sets the user-data compound tag, which is saved and serialized with this sub-level
     *
     * @param userDataTag the user-data compound tag
     */
    public void setUserDataTag(final CompoundNBT userDataTag) {
        this.userDataTag = userDataTag;
    }

    @Override
    public String toString() {
        return "ServerSubLevel" + super.toString();
    }
}
