package foundry.veil.api.network;

import net.minecraft.network.PacketBuffer;

/**
 * Base interface for Veil packets - shim for 1.16.5.
 */
public interface VeilPacket {
    void encode(PacketBuffer buf);
}