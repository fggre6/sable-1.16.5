package dev.ryanhcode.sable.network.udp;

import dev.ryanhcode.sable.network.packets.udp.SableUDPAuthenticationPacket;
import dev.ryanhcode.sable.network.packets.udp.SableUDPClientboundKeepAlivePacket;
import dev.ryanhcode.sable.network.packets.udp.SableUDPEchoPacket;
import dev.ryanhcode.sable.network.packets.udp.SableUDPServerboundAlivePacket;
import dev.ryanhcode.sable.network.StreamCodec;
import net.minecraft.network.PacketBuffer;

/**
 * UDP packet registry.
 *
 * <p>1.16.5 port: the dual snapshot packets are TCP-only in this version (they do not implement
 * {@link SableUDPPacket}), so SNAPSHOT / SNAPSHOT_INFO are intentionally not part of the UDP enum.</p>
 */
public enum SableUDPPacketType {
    PING(SableUDPEchoPacket.CODEC),
    AUTH(SableUDPAuthenticationPacket.CODEC),
    KEEP_ALIVE_CLIENTBOUND(SableUDPClientboundKeepAlivePacket.CODEC),
    ALIVE_SERVERBOUND(SableUDPServerboundAlivePacket.CODEC);

    public static final SableUDPPacketType[] VALUES = SableUDPPacketType.values();

    private final StreamCodec<PacketBuffer, ? extends SableUDPPacket> codec;

    SableUDPPacketType(final StreamCodec<PacketBuffer, ? extends SableUDPPacket> codec) {
        this.codec = codec;
    }

    public SableUDPPacket create(final PacketBuffer buf) {
        return this.codec.decode(buf);
    }

    public void write(final PacketBuffer buf, final SableUDPPacket packet) {
        //noinspection unchecked,rawtypes
        ((StreamCodec) this.codec).encode(buf, packet);
    }
}
