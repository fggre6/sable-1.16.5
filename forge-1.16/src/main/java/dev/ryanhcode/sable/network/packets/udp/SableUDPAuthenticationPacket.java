package dev.ryanhcode.sable.network.packets.udp;

import dev.ryanhcode.sable.network.udp.SableUDPPacket;
import dev.ryanhcode.sable.network.udp.SableUDPPacketType;
import dev.ryanhcode.sable.network.udp.SableUDPServer;
import dev.ryanhcode.sable.network.StreamCodec;
import net.minecraft.network.PacketBuffer;
import net.minecraft.server.MinecraftServer;

import java.net.InetSocketAddress;
import java.util.UUID;

public class SableUDPAuthenticationPacket implements SableUDPPacket  {
    private final String token;

    public SableUDPAuthenticationPacket(String token) {
        this.token = token;
    }

    public String token() { return this.token; }

    public static final StreamCodec<PacketBuffer, SableUDPAuthenticationPacket> CODEC = StreamCodec.of((buf, value) -> buf.writeUtf(value.token), buf -> new SableUDPAuthenticationPacket(buf.readUtf()));

    @Override
    public SableUDPPacketType getType() {
        return SableUDPPacketType.AUTH;
    }

    @Override
    public void handleServer(final MinecraftServer server, final InetSocketAddress sender) {
        final SableUDPServer udpServer = SableUDPServer.getServer(server);

        if (udpServer != null) {
            udpServer.receiveAuthenticationPacket(UUID.fromString(this.token), sender);
        }
    }
}
