package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.SableBufferUtils;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;

import java.util.UUID;

public class ClientboundRecentlySplitSubLevelPacket implements SableTCPPacket  {
    private final UUID splitSubLevelID;
    private final UUID splitFromID;
    private final Pose3d pose;

    public ClientboundRecentlySplitSubLevelPacket(UUID splitSubLevelID, UUID splitFromID, Pose3d pose) {
        this.splitSubLevelID = splitSubLevelID;
        this.splitFromID = splitFromID;
        this.pose = pose;
    }

    public UUID splitSubLevelID() { return this.splitSubLevelID; }

    public UUID splitFromID() { return this.splitFromID; }

    public Pose3d pose() { return this.pose; }

    public static final CustomPacketPayload.Type<ClientboundRecentlySplitSubLevelPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("recently_split_sub_level"));
    public static final StreamCodec<PacketBuffer, ClientboundRecentlySplitSubLevelPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ClientboundRecentlySplitSubLevelPacket::read);

    private static ClientboundRecentlySplitSubLevelPacket read(final PacketBuffer buf) {
        return new ClientboundRecentlySplitSubLevelPacket(
                buf.readUUID(),
                buf.readUUID(),
                SableBufferUtils.read(buf, new Pose3d())
        );
    }

    private void write(final PacketBuffer buf) {
        buf.writeUUID(this.splitSubLevelID);
        buf.writeUUID(this.splitFromID);
        SableBufferUtils.write(buf, this.pose);
    }

    @Override
    public void encode(PacketBuffer buf) {
        write(buf);
    }

    public void handle(final PacketContext context) {
        final SubLevelContainer container = SubLevelContainer.getContainer(context.level());
        if (container instanceof ClientSubLevelContainer) {
            final ClientSubLevelContainer clientContainer = (ClientSubLevelContainer) container;
            final SubLevel subLevel = container.getSubLevel(this.splitSubLevelID);
            final SubLevel splitFrom = container.getSubLevel(this.splitFromID);

            if (subLevel != null && splitFrom != null) {
                ((ClientSubLevel) subLevel).wasSplitFrom(clientContainer.getInterpolation(), (ClientSubLevel) splitFrom, this.pose);
            } else {
                Sable.LOGGER.error("Attempted to handle a recently split sub-level packet for a sub-level (or origin sub-level) that does not exist!");
            }
        }
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}