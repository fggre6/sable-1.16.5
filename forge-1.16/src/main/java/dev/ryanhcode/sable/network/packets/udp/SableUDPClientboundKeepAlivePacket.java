package dev.ryanhcode.sable.network.packets.udp;

import dev.ryanhcode.sable.mixinterface.udp.ConnectionExtension;
import dev.ryanhcode.sable.network.udp.AddressedSableUDPPacket;
import dev.ryanhcode.sable.network.udp.SableUDPPacket;
import dev.ryanhcode.sable.network.udp.SableUDPPacketType;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.client.Minecraft;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import net.minecraft.world.World;

import java.net.InetSocketAddress;

public class SableUDPClientboundKeepAlivePacket implements SableUDPPacket  {


    public SableUDPClientboundKeepAlivePacket() {

    }



    public static final StreamCodec<PacketBuffer, SableUDPClientboundKeepAlivePacket> CODEC = StreamCodec.of((buf, value) -> {}, buf -> new SableUDPClientboundKeepAlivePacket());

    @Override
    public SableUDPPacketType getType() {
        return SableUDPPacketType.KEEP_ALIVE_CLIENTBOUND;
    }

    @Override
    public void handleClient(final World level) {
        if (Minecraft.getInstance().getConnection() == null) {
            return;
        }

        final NetworkManager connection = Minecraft.getInstance().getConnection().getConnection();
        final ConnectionExtension connectionExtension = (ConnectionExtension) connection;
        final Channel channel = connectionExtension.sable$getUDPChannel();

        if (channel == null || !(connection.getRemoteAddress() instanceof InetSocketAddress)) {
            return;
        }

        final InetSocketAddress baseAddress = ((InetSocketAddress) connection.getRemoteAddress());
        final InetSocketAddress remoteAddress = new InetSocketAddress(baseAddress.getAddress(), baseAddress.getPort());

        channel.eventLoop().execute(() -> {
            final SableUDPServerboundAlivePacket packet = new SableUDPServerboundAlivePacket();

            final AddressedSableUDPPacket envelope = new AddressedSableUDPPacket(packet, remoteAddress);
            final ChannelFuture writeFuture = channel.writeAndFlush(envelope);

            writeFuture.addListener(ChannelFutureListener.FIRE_EXCEPTION_ON_FAILURE);
        });
    }
}
