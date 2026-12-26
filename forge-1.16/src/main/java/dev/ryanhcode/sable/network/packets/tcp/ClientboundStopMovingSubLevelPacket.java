package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

public class ClientboundStopMovingSubLevelPacket implements SableTCPPacket  {
    private final long plotCoordinate;

    public ClientboundStopMovingSubLevelPacket(long plotCoordinate) {
        this.plotCoordinate = plotCoordinate;
    }

    public long plotCoordinate() { return this.plotCoordinate; }


    public static final CustomPacketPayload.Type<ClientboundStopMovingSubLevelPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("stop_moving_sub_level"));
    public static final StreamCodec<PacketBuffer, ClientboundStopMovingSubLevelPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ClientboundStopMovingSubLevelPacket::read);

    private void write(final PacketBuffer buf) {
        buf.writeLong(this.plotCoordinate);
    }

    private static ClientboundStopMovingSubLevelPacket read(final PacketBuffer buf) {
        return new ClientboundStopMovingSubLevelPacket(buf.readLong());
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

        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container == null) {
            Sable.LOGGER.error("Received a sub-level movement packet for a level without a sub-level container");
            return;
        }

        final SubLevel subLevel = container.getSubLevel(ChunkPos.getX(this.plotCoordinate), ChunkPos.getZ(this.plotCoordinate));
        if (subLevel == null) {
            Sable.LOGGER.error("Received a sub-level movement packet for a non-existent sub-level");
            return;
        }

        if (!(subLevel instanceof ClientSubLevel)) {
            Sable.LOGGER.error("Client sub-level is not a client sub-level. How?");
            return;
        }

        final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
        clientSubLevel.receiveServerMovementStop();
    }
}