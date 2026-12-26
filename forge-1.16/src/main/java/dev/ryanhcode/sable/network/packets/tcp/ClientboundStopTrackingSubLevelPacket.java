package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

public class ClientboundStopTrackingSubLevelPacket implements SableTCPPacket  {
    private final long plotCoordinate;

    public ClientboundStopTrackingSubLevelPacket(long plotCoordinate) {
        this.plotCoordinate = plotCoordinate;
    }

    public long plotCoordinate() { return this.plotCoordinate; }


    public static final CustomPacketPayload.Type<ClientboundStopTrackingSubLevelPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("stop_tracking_sub_level"));
    public static final StreamCodec<PacketBuffer, ClientboundStopTrackingSubLevelPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ClientboundStopTrackingSubLevelPacket::read);

    private static ClientboundStopTrackingSubLevelPacket read(final PacketBuffer buf) {
        return new ClientboundStopTrackingSubLevelPacket(buf.readLong());
    }

    private void write(final PacketBuffer buf) {
        buf.writeLong(this.plotCoordinate);
    }

    @Override
    public void encode(PacketBuffer buf) {
        write(buf);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void handle(final PacketContext context) {
        final World level = context.level();
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container == null) {
            Sable.LOGGER.error("Received a sub-level tracking packet for a level without a sub-level container");
            return;
        }

        final int chunkX = ChunkPos.getX(this.plotCoordinate);
        final int chunkZ = ChunkPos.getZ(this.plotCoordinate);
        if (container.getSubLevel(chunkX, chunkZ) == null) {
            Sable.LOGGER.error("Received a sub-level tracking removal packet for unknown sub-level: {}, {}", chunkX, chunkZ);
            return;
        }
        container.removeSubLevel(chunkX, chunkZ);
    }
}