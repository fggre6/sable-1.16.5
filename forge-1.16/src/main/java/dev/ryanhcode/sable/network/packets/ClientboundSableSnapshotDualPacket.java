package dev.ryanhcode.sable.network.packets;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.SableBufferUtils;
import foundry.veil.api.network.handler.PacketContext;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;
import java.util.Objects;

public final class ClientboundSableSnapshotDualPacket implements SableTCPPacket {
    public static final CustomPacketPayload.Type<ClientboundSableSnapshotDualPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("snapshot_packet"));
    public static final StreamCodec<PacketBuffer, ClientboundSableSnapshotDualPacket> CODEC = StreamCodec.of((buf, value) -> value.encode(buf), ClientboundSableSnapshotDualPacket::decode);
    private final int interpolationTick;
    private final List<Entry> entries;

    public ClientboundSableSnapshotDualPacket(final int interpolationTick, final List<Entry> entries) {
        this.interpolationTick = interpolationTick;
        this.entries = entries;
    }


    @Override
    public void handle(final PacketContext context) {
        this.handleClient(context.level(), PacketReceiveMode.TCP);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Entry {
        private final long plotCoordinate;
        private final Pose3d pose;
        private final Vector3fc linearVelocity;
        private final Vector3fc angularVelocity;

        public Entry(long plotCoordinate, Pose3d pose, Vector3fc linearVelocity, Vector3fc angularVelocity) {
            this.plotCoordinate = plotCoordinate;
            this.pose = pose;
            this.linearVelocity = linearVelocity;
            this.angularVelocity = angularVelocity;
        }

        public long plotCoordinate() { return this.plotCoordinate; }

        public Pose3d pose() { return this.pose; }

        public Vector3fc linearVelocity() { return this.linearVelocity; }

        public Vector3fc angularVelocity() { return this.angularVelocity; }
    }

    public static ClientboundSableSnapshotDualPacket decode(final PacketBuffer buf) {
        return new ClientboundSableSnapshotDualPacket(buf.readInt(), readList(buf));
    }

    private static List<Entry> readList(final PacketBuffer buf) {
        final List<Entry> list = new ObjectArrayList<>();

        final int length = buf.readVarInt();

        for (int i = 0; i < length; i++) {
            list.add(new Entry(buf.readLong(), SableBufferUtils.read(buf, new Pose3d()), SableBufferUtils.read(buf, new Vector3f()), SableBufferUtils.read(buf, new Vector3f())));
        }

        return list;
    }

    public void encode(final PacketBuffer buf) {
        buf.writeInt(this.interpolationTick);
        buf.writeVarInt(this.entries.size());
        for (final Entry entry : this.entries) {
            buf.writeLong(entry.plotCoordinate());
            SableBufferUtils.write(buf, entry.pose());
            SableBufferUtils.write(buf, entry.linearVelocity());
            SableBufferUtils.write(buf, entry.angularVelocity());
        }
    }

    private void handleClient(final World level, final PacketReceiveMode packetReceiveMode) {
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container == null) {
            Sable.LOGGER.error("Received a sub-level movement packet for a level without a sub-level container");
            return;
        }

        for (final Entry entry : this.entries) {
            final SubLevel subLevel = container.getSubLevel(ChunkPos.getX(entry.plotCoordinate()), ChunkPos.getZ(entry.plotCoordinate()));

            if (!(subLevel instanceof ClientSubLevel)) {
                Sable.LOGGER.error("Received a sub-level movement packet for a non-existent sub-level");
                continue;
            }

            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
            ((ClientSubLevelContainer) container).getInterpolation()
                    .receiveSnapshot(clientSubLevel.getInterpolator(), this.interpolationTick, entry.pose(), packetReceiveMode);
        }
    }

    public List<Entry> entries() {
        return this.entries;
    }

    @Override
    public boolean equals(final Object obj) {
        if (obj == this) return true;
        if (obj == null || obj.getClass() != this.getClass()) return false;
        final ClientboundSableSnapshotDualPacket that = (ClientboundSableSnapshotDualPacket) obj;
        return Objects.equals(this.entries, that.entries);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.entries);
    }

    @Override
    public String toString() {
        return "ClientboundSableSnapshotDualPacket[" +
                "entries=" + this.entries + ']';
    }

}
