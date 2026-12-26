package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.SableBufferUtils;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.world.server.ServerWorld;
import org.joml.Vector3d;

import java.util.UUID;

/**
 * Gizmo movement packet
 *
 * @param subLevel sub-level id
 * @param position position
 */
public class ServerboundGizmoMoveSubLevelPacket implements SableTCPPacket  {
    private final UUID subLevel;
    private final Vector3d position;

    public ServerboundGizmoMoveSubLevelPacket(UUID subLevel, Vector3d position) {
        this.subLevel = subLevel;
        this.position = position;
    }

    public UUID subLevel() { return this.subLevel; }

    public Vector3d position() { return this.position; }


    public static final CustomPacketPayload.Type<ServerboundGizmoMoveSubLevelPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("gizmo_move_sub_level"));
    public static final StreamCodec<PacketBuffer, ServerboundGizmoMoveSubLevelPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ServerboundGizmoMoveSubLevelPacket::read);

    private static ServerboundGizmoMoveSubLevelPacket read(final PacketBuffer buf) {
        return new ServerboundGizmoMoveSubLevelPacket(
                buf.readUUID(),
                SableBufferUtils.read(buf, new Vector3d())
        );
    }

    private void write(final PacketBuffer buf) {
        buf.writeUUID(this.subLevel);
        SableBufferUtils.write(buf, this.position);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void encode(PacketBuffer buf) {
        write(buf);
    }

    @Override
    public void handle(final PacketContext context) {
        final ServerWorld level = (ServerWorld) context.level();

        final ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(level);

        if (!context.player().hasPermissions(1)) {
            Sable.LOGGER.warn("Player {} tried to move a sub-level with gizmo without permission", context.player().getGameProfile().getName());
            return;
        }

        if (container == null) {
            Sable.LOGGER.error("Received a gizmo movement packet for a level without a sub-level container");
            return;
        }

        final SubLevel subLevel = container.getSubLevel(this.subLevel);
        if (subLevel instanceof ServerSubLevel) {
            // 1.16.5: Pose3d has no setPosition(); use position().set()
            ((ServerSubLevel) subLevel).logicalPose().position().set(this.position);
        }
    }
}