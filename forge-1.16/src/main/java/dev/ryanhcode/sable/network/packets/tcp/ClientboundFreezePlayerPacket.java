package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.util.SableBufferUtils;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.entity.player.PlayerEntity;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.UUID;

public class ClientboundFreezePlayerPacket implements SableTCPPacket  {
    private final UUID subLevelID;
    private final Vector3dc localPosition;

    public ClientboundFreezePlayerPacket(UUID subLevelID, Vector3dc localPosition) {
        this.subLevelID = subLevelID;
        this.localPosition = localPosition;
    }

    public UUID subLevelID() { return this.subLevelID; }

    public Vector3dc localPosition() { return this.localPosition; }


    public static final CustomPacketPayload.Type<ClientboundFreezePlayerPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("freeze_player"));
    public static final StreamCodec<PacketBuffer, ClientboundFreezePlayerPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ClientboundFreezePlayerPacket::read);

    private static ClientboundFreezePlayerPacket read(final PacketBuffer buf) {
        return new ClientboundFreezePlayerPacket(buf.readUUID(), SableBufferUtils.read(buf, new Vector3d()));
    }

    private void write(final PacketBuffer buf) {
        buf.writeUUID(this.subLevelID);
        SableBufferUtils.write(buf, this.localPosition);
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
        final PlayerEntity player = (PlayerEntity) context.player();
        if (player == null) {
            return;
        }
    }
}