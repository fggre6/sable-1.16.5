package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.network.client.ClientSableInterpolationState;
import dev.ryanhcode.sable.network.client.SubLevelSnapshotInterpolator;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.util.SableBufferUtils;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class ClientboundStartTrackingSubLevelPacket implements SableTCPPacket  {
    private final long plotCoordinate;
    private final UUID subLevelID;
    private final Pose3dc lastPose;
    private final Pose3d pose;
    private final BoundingBox3ic bounds;
    private final String name;
    private final int gameTick;

    public ClientboundStartTrackingSubLevelPacket(long plotCoordinate, UUID subLevelID, Pose3dc lastPose, Pose3d pose, BoundingBox3ic bounds, @Nullable String name, int gameTick) {
        this.plotCoordinate = plotCoordinate;
        this.subLevelID = subLevelID;
        this.lastPose = lastPose;
        this.pose = pose;
        this.bounds = bounds;
        this.name = name;
        this.gameTick = gameTick;
    }

    public long plotCoordinate() { return this.plotCoordinate; }

    public UUID subLevelID() { return this.subLevelID; }

    public Pose3dc lastPose() { return this.lastPose; }

    public Pose3d pose() { return this.pose; }

    public BoundingBox3ic bounds() { return this.bounds; }

    public String name() { return this.name; }

    public int gameTick() { return this.gameTick; }


    public static final CustomPacketPayload.Type<ClientboundStartTrackingSubLevelPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("start_tracking_sub_level"));

    public static final StreamCodec<PacketBuffer, ClientboundStartTrackingSubLevelPacket> CODEC = StreamCodec.of((buf, value) ->
            value.write(buf), ClientboundStartTrackingSubLevelPacket::read);

    private void write(final PacketBuffer buf) {
        buf.writeLong(this.plotCoordinate);
        buf.writeUUID(this.subLevelID);

        SableBufferUtils.write(buf, this.lastPose);
        SableBufferUtils.write(buf, this.pose);
        SableBufferUtils.write(buf, this.bounds);

        buf.writeBoolean(this.name != null);
        if (this.name != null) {
            buf.writeUtf(this.name);
        }

        buf.writeInt(this.gameTick);
    }

    private static ClientboundStartTrackingSubLevelPacket read(final PacketBuffer buf) {
        return new ClientboundStartTrackingSubLevelPacket(buf.readLong(), buf.readUUID(), SableBufferUtils.read(buf, new Pose3d()), SableBufferUtils.read(buf, new Pose3d()), SableBufferUtils.read(buf, new BoundingBox3i()), buf.readBoolean() ? buf.readUtf() : null, buf.readInt());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void encode(PacketBuffer buf) {
        write(buf);
    }

    @Override
    public void handle(final PacketContext context) {
        final World level = context.level();

        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK-CLIENT",
                "StartTracking.handle: level=%s, plotCoord=(%d,%d), uuid=%s",
                level == null ? "NULL" : level.dimension().location(),
                ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate), this.subLevelID);

        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (!(container instanceof ClientSubLevelContainer)) {
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK-CLIENT",
                    "ERROR: container=%s is not ClientSubLevelContainer",
                    container == null ? "NULL" : container.getClass().getSimpleName());
            return;
        }

        final ClientSubLevelContainer clientContainer = (ClientSubLevelContainer) container;
        final ClientSubLevel subLevel = (ClientSubLevel) clientContainer.allocateSubLevel(this.subLevelID, ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate), new Pose3d(this.lastPose));

        final SubLevelSnapshotInterpolator interpolator = subLevel.getInterpolator();

        interpolator.receiveSnapshot(this.gameTick - 1, this.lastPose);
        interpolator.receiveSnapshot(this.gameTick, this.pose);

        final ClientSableInterpolationState interpolationState = clientContainer.getInterpolation();

        if (!interpolationState.isStopped()) {
            subLevel.setInitialPosesFrom(interpolationState);
        }

        interpolator.setFirstPoses(this.pose, this.lastPose);

        subLevel.getPlot().setBoundingBox(this.bounds);
        subLevel.forceUpdateBounds();
        // Create the initial render data (matching high version)
        subLevel.updateRenderData();

        if (this.name != null) {
            subLevel.setName(this.name);
        }

        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("TRACK-CLIENT",
                "StartTracking OK: uuid=%s, plot=(%d,%d), lastPose.pos=(%.2f,%.2f,%.2f), logicalPose.pos=(%.2f,%.2f,%.2f), bounds=[(%d,%d,%d)->(%d,%d,%d)], name=%s",
                this.subLevelID,
                ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate),
                this.lastPose.position().x(), this.lastPose.position().y(), this.lastPose.position().z(),
                this.pose.position().x(), this.pose.position().y(), this.pose.position().z(),
                this.bounds.minX(), this.bounds.minY(), this.bounds.minZ(),
                this.bounds.maxX(), this.bounds.maxY(), this.bounds.maxZ(),
                this.name);
    }
}