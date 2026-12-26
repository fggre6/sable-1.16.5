package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;

public class ClientboundEnterGizmoPacket implements SableTCPPacket  {

    public ClientboundEnterGizmoPacket() {
    }

    public static final CustomPacketPayload.Type<ClientboundEnterGizmoPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("enter_gizmo_mode"));
    public static final StreamCodec<PacketBuffer, ClientboundEnterGizmoPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ClientboundEnterGizmoPacket::read);

    private static ClientboundEnterGizmoPacket read(final PacketBuffer buf) {
        return new ClientboundEnterGizmoPacket();
    }

    private void write(final PacketBuffer buf) {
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
    }
}