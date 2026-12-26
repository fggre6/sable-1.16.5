package dev.ryanhcode.sable.network.udp;

import io.netty.channel.ChannelPipeline;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.PacketDirection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.net.InetSocketAddress;

public interface SableUDPPacket {

    /**
     * Configures the UDP datagram pipeline.
     *
     * <p>1.16.5 port: Minecraft's frame handlers (Varint21FrameDecoder / BandwidthDebugMonitor /
     * ProtocolSwapHandler) do not exist in this version, and UDP datagrams are already message
     * framed by the transport, so only the Sable packet decoder/encoder are installed.</p>
     */
    static void configureSerialization(final ChannelPipeline pipeline, final PacketDirection direction, final boolean memoryOnly, @Nullable final Object debugMonitor) {
        pipeline.addLast("sable_udp_decoder", new SableUDPPacketDecoder());
        pipeline.addLast("sable_udp_encoder", new SableUDPPacketEncoder());
    }

    static void configureInMemoryPipeline(final ChannelPipeline channelPipeline, final PacketDirection direction) {
        configureSerialization(channelPipeline, direction, true, null);
    }

    SableUDPPacketType getType();

    default void handleClient(final World level) {

    }

    default void handleServer(final MinecraftServer server, final InetSocketAddress sender) {

    }
}
