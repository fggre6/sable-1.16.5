package dev.ryanhcode.sable.network.packets;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.world.World;

public final class ClientboundSableSnapshotInfoDualPacket implements SableTCPPacket {
    public static final CustomPacketPayload.Type<ClientboundSableSnapshotInfoDualPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("snapshot_info_packet"));
    public static final StreamCodec<PacketBuffer, ClientboundSableSnapshotInfoDualPacket> CODEC = StreamCodec.of((buf, value) -> value.encode(buf), ClientboundSableSnapshotInfoDualPacket::decode);
    private final int msSinceLast;
    private final int gameTick;
    private final boolean stopped;

    public ClientboundSableSnapshotInfoDualPacket(final int msSinceLast, final int gameTick, final boolean stopped) {
        this.msSinceLast = msSinceLast;
        this.gameTick = gameTick;
        this.stopped = stopped;
    }

    public static ClientboundSableSnapshotInfoDualPacket decode(final PacketBuffer buf) {
        return new ClientboundSableSnapshotInfoDualPacket(buf.readInt(), buf.readInt(), buf.readBoolean());
    }

    @Override
    public void handle(final PacketContext context) {
        this.handleClient(context.level());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(final PacketBuffer buf) {
        buf.writeInt(this.msSinceLast);
        buf.writeInt(this.gameTick);
        buf.writeBoolean(this.stopped);
    }

    private void handleClient(final World level) {
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container == null) {
            Sable.LOGGER.error("Received a sub-level movement packet for a level without a sub-level container");
            return;
        }

        ((ClientSubLevelContainer) container).getInterpolation()
                .receiveInfo(this.msSinceLast, this.gameTick, this.stopped);
    }
}