package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.SubLevel;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class ClientboundChangeSubLevelNamePacket implements SableTCPPacket  {
    private final UUID subLevelID;
    private final String name;

    public ClientboundChangeSubLevelNamePacket(UUID subLevelID, @Nullable String name) {
        this.subLevelID = subLevelID;
        this.name = name;
    }

    public UUID subLevelID() { return this.subLevelID; }

    public String name() { return this.name; }

    public static final CustomPacketPayload.Type<ClientboundChangeSubLevelNamePacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("change_sub_level_name"));
    public static final StreamCodec<PacketBuffer, ClientboundChangeSubLevelNamePacket> CODEC = StreamCodec.of(
            (buf, value) -> value.write(buf),
            ClientboundChangeSubLevelNamePacket::read
    );

    private static ClientboundChangeSubLevelNamePacket read(final PacketBuffer buf) {
        UUID subLevelID = buf.readUUID();
        String name = buf.readBoolean() ? buf.readUtf() : null;
        return new ClientboundChangeSubLevelNamePacket(subLevelID, name);
    }

    private void write(final PacketBuffer buf) {
        buf.writeUUID(this.subLevelID);
        buf.writeBoolean(this.name != null);
        if (this.name != null) {
            buf.writeUtf(this.name);
        }
    }

    @Override
    public void encode(PacketBuffer buf) {
        write(buf);
    }

    public void handle(final PacketContext context) {
        final SubLevelContainer container = SubLevelContainer.getContainer(context.level());
        if (container != null) {
            final SubLevel subLevel = container.getSubLevel(this.subLevelID);

            if (subLevel != null) {
                subLevel.setName(this.name);
            } else {
                Sable.LOGGER.error("Attempted to set name for a client sub-level that does not exist!");
            }
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}