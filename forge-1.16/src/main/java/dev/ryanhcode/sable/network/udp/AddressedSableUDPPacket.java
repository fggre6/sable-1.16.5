package dev.ryanhcode.sable.network.udp;

import java.net.InetSocketAddress;
import java.net.SocketAddress;

/**
 * A {@link SableUDPPacket} that has been addressed to a specific {@link SocketAddress}
 */
public class AddressedSableUDPPacket {
    private final SableUDPPacket packet;
    private final InetSocketAddress address;

    public AddressedSableUDPPacket(SableUDPPacket packet, InetSocketAddress address) {
        this.packet = packet;
        this.address = address;
    }

    public SableUDPPacket packet() { return this.packet; }

    public InetSocketAddress address() { return this.address; }

}