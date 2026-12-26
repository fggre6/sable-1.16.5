package dev.ryanhcode.sable.sublevel.system;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.SableConfig;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.api.sublevel.SubLevelTrackingPlugin;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundStartTrackingSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFinalizeSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundStopTrackingSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundChangeBoundsSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundRecentlySplitSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundStopMovingSubLevelPacket;
import dev.ryanhcode.sable.network.packets.ClientboundSableSnapshotDualPacket;
import dev.ryanhcode.sable.network.packets.ClientboundSableSnapshotInfoDualPacket;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.ryanhcode.sable.sublevel.plot.SubLevelPlayerChunkSender;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import foundry.veil.api.network.VeilPacket;
import foundry.veil.api.network.VeilPacketManager;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.network.play.IClientPlayNetHandler;
import net.minecraft.network.IPacket;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.ChunkPos;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;

import java.util.*;

/**
 * Handles the loading and unloading of {@link SubLevel SubLevels} for {@link ServerPlayerEntity ServerPlayerEntities}.
 */
public class SubLevelTrackingSystem implements SubLevelObserver {
    private final ServerWorld level;
    private final List<SubLevel> additionQueue = new ObjectArrayList<>();
    private final Set<UUID> currentlyUpdatingPlayers = new ObjectOpenHashSet<>();
    private final Set<UUID> pluginNeededPlayers = new ObjectOpenHashSet<>();
    private final List<SubLevelTrackingPlugin> plugins = new ObjectArrayList<>();
    private int interpolationTick;
    private long lastSendMs = -1;

    public SubLevelTrackingSystem(final ServerWorld level) {
        this.level = level;
    }

    private static long getSubLevelLong(final ServerSubLevel subLevel, final SubLevelContainer subLevels) {
        final Vector2i origin = subLevels.getOrigin();
        final ChunkPos plotPos = subLevel.getPlot().plotPos;
        return ChunkPos.asLong(plotPos.x - origin.x, plotPos.z - origin.y);
    }

    private boolean shouldLoad(final PlayerEntity player, final Vector3dc entityPosition) {
        final double trackingRange = SableConfig.SUB_LEVEL_TRACKING_RANGE.get();
        return entityPosition.distanceSquared(player.getX(), player.getY(), player.getZ()) < trackingRange * trackingRange;
    }

    @Override
    public void onSubLevelAdded(final SubLevel subLevel) {
        this.additionQueue.add(subLevel);
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK", "onSubLevelAdded: subLevel=%s, plot=(%d,%d), additionQueue size=%d",
                subLevel, subLevel.getPlot().plotPos.x, subLevel.getPlot().plotPos.z, this.additionQueue.size());
    }

    @Override
    public void onSubLevelRemoved(final SubLevel subLevel, final SubLevelRemovalReason reason) {
        this.additionQueue.remove(subLevel);
        final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
        this.sendRemoval(this.serverWidePlayerSink(serverSubLevel), serverSubLevel);
    }

    public VeilPacketManager.PacketSink serverWidePlayerSink(final ServerSubLevel serverSubLevel) {
        return packet -> {
            for (final UUID uuid : serverSubLevel.getTrackingPlayers()) {
                final ServerPlayerEntity player = this.level.getServer().getPlayerList().getPlayer(uuid);

                if (player != null) {
                    VeilPacketManager.player(player).sendPacket(packet);
                }
            }
        };
    }

    private void collectPlayers(final Vector3d position, final Collection<UUID> tracking) {
        for (final ServerPlayerEntity player : this.level.players()) {
            if (this.shouldLoad(player, position)) {
                tracking.add(player.getGameProfile().getId());
            }
        }
    }

    private void sendFullSync(final ServerPlayerEntity player, final ServerSubLevel subLevel, @Nullable final VeilPacket extraPacket) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container == null) {
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK", "sendFullSync: container is NULL, aborting");
            return;
        }

        final long l = getSubLevelLong(subLevel, container);

        final LevelPlot plot = subLevel.getPlot();

        final Collection<PlotChunkHolder> chunks = plot.getLoadedChunks();
        final VeilPacketManager.PacketSink sink = VeilPacketManager.player(player);

        final Vector3dc pos = subLevel.logicalPose().position();
        final Vector3dc lastPos = subLevel.lastPose().position();
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK",
                "sendFullSync: player=%s, subLevel=%s, plot=(%d,%d), plotLong=%d, chunks=%d, logicalPos=(%.2f,%.2f,%.2f), lastPos=(%.2f,%.2f,%.2f), bounds=%s",
                player.getName().getString(), subLevel, plot.plotPos.x, plot.plotPos.z, l, chunks.size(),
                pos.x(), pos.y(), pos.z(),
                lastPos.x(), lastPos.y(), lastPos.z(),
                plot.getBoundingBox().toString());

        sink.sendPacket(new ClientboundStartTrackingSubLevelPacket(l, subLevel.getUniqueId(), subLevel.lastPose(), subLevel.logicalPose(), plot.getBoundingBox(), subLevel.getName(), this.interpolationTick));
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK", "  -> StartTracking packet sent");

        if (extraPacket != null) {
            sink.sendPacket(extraPacket);
        }

        int chunkSent = 0;
        for (final PlotChunkHolder chunk : chunks) {
            SubLevelPlayerChunkSender.sendChunk(player.connection::send, plot.getLightEngine(), chunk.getChunk());
            chunkSent++;
        }
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK", "  -> %d chunk packets sent", chunkSent);

        sink.sendPacket(new ClientboundFinalizeSubLevelPacket(l));
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK", "  -> Finalize packet sent");

        for (final PlotChunkHolder chunk : chunks) {
            SubLevelPlayerChunkSender.sendChunkPoiData(this.level, chunk.getChunk());
        }
    }

    /**
     * Sends a removal packet for a sub-level.
     */
    private void sendRemoval(final VeilPacketManager.PacketSink sink, final ServerSubLevel subLevel) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container == null) {
            return;
        }

        final long l = getSubLevelLong(subLevel, container);
        sink.sendPacket(new ClientboundStopTrackingSubLevelPacket(l));
    }

    @Override
    public void tick(final SubLevelContainer container) {
        if (!this.additionQueue.isEmpty()) {
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK",
                    "tick: additionQueue=%d, allSubLevels=%d",
                    this.additionQueue.size(), container.getAllSubLevels().size());
        }
        for (final SubLevel subLevel : this.additionQueue) {
            if (subLevel.isRemoved()) {
                continue;
            }

            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;

            final Collection<UUID> tracking = serverSubLevel.getTrackingPlayers();
            final Vector3d position = subLevel.logicalPose().position();

            this.collectPlayers(position, tracking);

            final UUID splitFromSubLevelID = serverSubLevel.getSplitFromSubLevel();
            final SubLevel splitFromSubLevel = splitFromSubLevelID != null ? container.getSubLevel(splitFromSubLevelID) : null;

            for (final UUID uuid : tracking) {
                final ServerPlayerEntity player = (ServerPlayerEntity) this.level.getPlayerByUUID(uuid);

                if (player == null) {
                    throw new IllegalStateException("Player not found immediately after tracking initializes");
                }

                VeilPacket extraPacket = null;

                if (splitFromSubLevelID != null && splitFromSubLevel != null) {
                    extraPacket = new ClientboundRecentlySplitSubLevelPacket(
                            serverSubLevel.getUniqueId(),
                            splitFromSubLevel.getUniqueId(),
                            serverSubLevel.getSplitFromPose()
                    );
                }

                this.sendFullSync(player, serverSubLevel, extraPacket);
            }

            serverSubLevel.clearSplitFrom();
        }
        this.additionQueue.clear();

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isRemoved()) {
                continue;
            }
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;

            final Collection<UUID> tracking = serverSubLevel.getTrackingPlayers();
            final Vector3dc entityPos = subLevel.logicalPose().position();

            final Iterator<UUID> iter = tracking.iterator();
            while (iter.hasNext()) {
                final UUID uuid = iter.next();

                final ServerPlayerEntity player = (ServerPlayerEntity) this.level.getPlayerByUUID(uuid);

                if (player == null) {
                    final ServerPlayerEntity serverWidePlayer = this.level.getServer().getPlayerList().getPlayer(uuid);

                    if (serverWidePlayer != null) {
                        this.sendRemoval(VeilPacketManager.player(serverWidePlayer), serverSubLevel);
                    }

                    iter.remove();
                    continue;
                }

                if (!this.shouldLoad(player, entityPos)) {
                    this.sendRemoval(VeilPacketManager.player(player), serverSubLevel);
                    iter.remove();
                }
            }

            for (final ServerPlayerEntity player : this.level.players()) {
                final UUID uuid = player.getGameProfile().getId();
                if (this.shouldLoad(player, entityPos) && !tracking.contains(uuid)) {
                    tracking.add(uuid);
                    this.sendFullSync(player, serverSubLevel, null);
                }
            }
        }

        this.sendBoundsUpdates(container);
        this.sendMovementUpdates(container);
    }

    /**
     * Sends updates regarding sub-level plot bound changes to all tracking players
     *
     * @param container the sublevels to send updates for
     */
    private void sendBoundsUpdates(final SubLevelContainer container) {
        for (final SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isRemoved()) {
                continue;
            }
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;

            final BoundingBox3ic plotBounds = serverSubLevel.getPlot().getBoundingBox();
            final BoundingBox3i lastNetworkedBounds = serverSubLevel.lastNetworkedBoundingBox();

            if (!plotBounds.equals(lastNetworkedBounds)) {
                lastNetworkedBounds.set(plotBounds.minX(), plotBounds.minY(), plotBounds.minZ(),
                        plotBounds.maxX(), plotBounds.maxY(), plotBounds.maxZ());

                final long l = getSubLevelLong(serverSubLevel, container);
                serverSubLevel.playerSink().sendPacket(new ClientboundChangeBoundsSubLevelPacket(l, plotBounds));
            }
        }
    }

    public int getInterpolationTick() {
        return this.interpolationTick;
    }

    /**
     * Sends updates regarding sub-level movement to all tracking players.
     * <p>
     * 1.16.5 port: uses TCP only (no UDP fallback). Packets are sent individually
     * since 1.16.5 has no {@code ClientboundBundlePacket}.
     *
     * @param container the sublevels to send updates for
     */
    private void sendMovementUpdates(final SubLevelContainer container) {
        // We want to batch updates we send to players, so we'll collect them here
        final Map<UUID, List<SubLevelUpdateTicket>> movementUpdates = new Object2ObjectOpenHashMap<>();

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel.isRemoved()) {
                continue;
            }
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            final Collection<UUID> tracking = serverSubLevel.getTrackingPlayers();
            SubLevelUpdateTicket.UpdateTicketType type = SubLevelUpdateTicket.UpdateTicketType.MOVE;

            if (!serverSubLevel.logicalPose().withinTolerance(serverSubLevel.lastNetworkedPose(), 0.015 / 16.0, Math.toRadians(0.015))) {
                serverSubLevel.lastNetworkedPose().set(serverSubLevel.logicalPose());
                serverSubLevel.setLastNetworkedStopped(false);
            } else {
                if (!serverSubLevel.getLastNetworkedStopped()) {
                    type = SubLevelUpdateTicket.UpdateTicketType.STOP;
                    serverSubLevel.setLastNetworkedStopped(true);
                } else {
                    continue;
                }
            }

            for (final UUID uuid : tracking) {
                final ServerPlayerEntity player = (ServerPlayerEntity) this.level.getPlayerByUUID(uuid);

                if (player == null) {
                    continue;
                }

                final List<SubLevelUpdateTicket> playerUpdates = movementUpdates.computeIfAbsent(uuid, (p) -> new ArrayList<>());
                playerUpdates.add(new SubLevelUpdateTicket(serverSubLevel, type));
            }
        }

        final long ms = System.currentTimeMillis();
        final int msSinceLastSend;
        if (this.lastSendMs == -1) {
            // 1.16.5: no tickRateManager, default to 20 TPS (50ms per tick)
            msSinceLastSend = 50;
        } else {
            msSinceLastSend = (int) (ms - this.lastSendMs);
        }
        this.lastSendMs = ms;

        this.pluginNeededPlayers.clear();
        for (final SubLevelTrackingPlugin plugin : this.plugins) {
            for (final UUID neededPlayer : plugin.neededPlayers()) {
                this.pluginNeededPlayers.add(neededPlayer);
            }
        }

        this.currentlyUpdatingPlayers.addAll(movementUpdates.keySet());
        this.currentlyUpdatingPlayers.addAll(this.pluginNeededPlayers);

        final Iterator<UUID> currentlyUpdatingIter = this.currentlyUpdatingPlayers.iterator();
        while (currentlyUpdatingIter.hasNext()) {
            final UUID uuid = currentlyUpdatingIter.next();

            final ServerPlayerEntity player = (ServerPlayerEntity) this.level.getPlayerByUUID(uuid);
            if (player == null) {
                currentlyUpdatingIter.remove();
                continue;
            }

            if (!movementUpdates.containsKey(uuid)) {
                if (this.pluginNeededPlayers.contains(uuid)) {
                    VeilPacketManager.player(player).sendPacket(new ClientboundSableSnapshotInfoDualPacket(msSinceLastSend, this.interpolationTick, false));
                    continue;
                }

                VeilPacketManager.player(player).sendPacket(new ClientboundSableSnapshotInfoDualPacket(msSinceLastSend, this.interpolationTick, true));
                currentlyUpdatingIter.remove();
            }
        }

        for (final SubLevelTrackingPlugin plugin : this.plugins) {
            plugin.sendTrackingData(this.interpolationTick);
        }

        for (final Map.Entry<UUID, List<SubLevelUpdateTicket>> entry : movementUpdates.entrySet()) {
            final UUID uuid = entry.getKey();
            final ServerPlayerEntity player = (ServerPlayerEntity) this.level.getPlayerByUUID(uuid);

            final List<SubLevelUpdateTicket> toUpdate = entry.getValue();
            final List<ClientboundSableSnapshotDualPacket.Entry> entries = new ObjectArrayList<>();

            for (final SubLevelUpdateTicket ticket : toUpdate) {
                final ServerSubLevel serverSubLevel = (ServerSubLevel) ticket.subLevels();
                final long l = getSubLevelLong(serverSubLevel, container);

                switch (ticket.type()) {
                    case STOP:
                        VeilPacketManager.player(player).sendPacket(new ClientboundStopMovingSubLevelPacket(l));
                        break;
                    case MOVE: {
                        final Vector3f linearVelocity = new Vector3f((float) serverSubLevel.latestLinearVelocity.x, (float) serverSubLevel.latestLinearVelocity.y, (float) serverSubLevel.latestLinearVelocity.z);
                        final Vector3f angularVelocity = new Vector3f((float) serverSubLevel.latestAngularVelocity.x, (float) serverSubLevel.latestAngularVelocity.y, (float) serverSubLevel.latestAngularVelocity.z);
                        entries.add(new ClientboundSableSnapshotDualPacket.Entry(l, serverSubLevel.logicalPose(), linearVelocity, angularVelocity));
                        break;
                    }
                }
            }

            // 1.16.5: no ClientboundBundlePacket, so send info and snapshot packets sequentially
            final int maxBatchSize = 16;

            if (!entries.isEmpty()) {
                // Send the info packet first so the client knows the timing
                VeilPacketManager.player(player).sendPacket(new ClientboundSableSnapshotInfoDualPacket(msSinceLastSend, this.interpolationTick, false));

                final Iterator<ClientboundSableSnapshotDualPacket.Entry> iter = entries.iterator();
                while (iter.hasNext()) {
                    final List<ClientboundSableSnapshotDualPacket.Entry> batch = new ObjectArrayList<>();

                    for (int i = 0; i < maxBatchSize && iter.hasNext(); i++) {
                        batch.add(iter.next());
                    }

                    VeilPacketManager.player(player).sendPacket(new ClientboundSableSnapshotDualPacket(this.interpolationTick, batch));
                }
            }
        }

        this.interpolationTick++;
    }

    /**
     * Other mods or projects may want to piggyback off of the snapshot interpolation
     * system so that their content can also abide by it and benefit from its improvements.
     */
    public void addTrackingPlugin(final SubLevelTrackingPlugin plugin) {
        if (this.plugins.contains(plugin)) {
            return;
        }
        this.plugins.add(plugin);
    }

    private static class SubLevelUpdateTicket {
        private final SubLevel subLevels;
        private final UpdateTicketType type;

        public SubLevelUpdateTicket(SubLevel subLevels, UpdateTicketType type) {
            this.subLevels = subLevels;
            this.type = type;
        }

        public SubLevel subLevels() { return this.subLevels; }

        public UpdateTicketType type() { return this.type; }

        private enum UpdateTicketType {
            STOP,
            MOVE
        }
    }
}
