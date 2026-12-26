package dev.ryanhcode.sable.network.tcp;

import dev.ryanhcode.sable.network.CustomPacketPayload;
import foundry.veil.api.network.VeilPacket;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;

/**
 * Base interface for Sable TCP packets.
 * Extends VeilPacket to integrate with the VeilPacketManager shim.
 */
public interface SableTCPPacket extends VeilPacket, CustomPacketPayload {

    void handle(PacketContext context);

    /**
     * Decode method - each packet implements this to deserialize from buffer.
     */
    static <T extends SableTCPPacket> T decode(PacketBuffer buf) {
        throw new UnsupportedOperationException("Each packet must implement its own decode");
    }
}