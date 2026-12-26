package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFreezePlayerPacket;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.util.math.BlockPos;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.UUID;

/**
 * Serverbound packet for punching a SubLevel to apply an impulse.
 * Adapted to 1.16.5 SableTCPPacket interface (uses PacketBuffer/PacketContext).
 */
public class ServerboundPunchSubLevelPacket implements SableTCPPacket {
    private BlockPos blockPos;
    private Vector3d hitPosition;
    private Vector3d hitDirection;

    public ServerboundPunchSubLevelPacket() {
    }

    public ServerboundPunchSubLevelPacket(final BlockPos blockPos, final Vector3dc hitPosition, final Vector3dc hitDirection) {
        this.blockPos = blockPos;
        this.hitPosition = new Vector3d(hitPosition);
        this.hitDirection = new Vector3d(hitDirection);
    }

    public static final CustomPacketPayload.Type<ServerboundPunchSubLevelPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("punch_sub_level"));
    public static final StreamCodec<PacketBuffer, ServerboundPunchSubLevelPacket> CODEC = StreamCodec.of((buf, value) -> value.write(buf), ServerboundPunchSubLevelPacket::read);

    private void write(final PacketBuffer buf) {
        buf.writeBlockPos(this.blockPos);
        buf.writeDouble(this.hitPosition.x());
        buf.writeDouble(this.hitPosition.y());
        buf.writeDouble(this.hitPosition.z());
        buf.writeDouble(this.hitDirection.x());
        buf.writeDouble(this.hitDirection.y());
        buf.writeDouble(this.hitDirection.z());
    }

    private static ServerboundPunchSubLevelPacket read(final PacketBuffer buf) {
        final ServerboundPunchSubLevelPacket packet = new ServerboundPunchSubLevelPacket();
        packet.blockPos = buf.readBlockPos();
        packet.hitPosition = new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
        packet.hitDirection = new Vector3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
        return packet;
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
        // 1.16.5: PacketContext has no enqueueWork; run directly on the network thread.
        // ServerPlayerEntity is the sender for serverbound packets.
        if (!(context.player() instanceof ServerPlayerEntity)) {
            return;
        }

        final ServerPlayerEntity player = (ServerPlayerEntity) context.player();

        // Sable.HELPER.getContaining() returns SubLevelAccess at compile time; cast to SubLevel
        final SubLevel targetSubLevel = (SubLevel) Sable.HELPER.getContaining(player.level, this.hitPosition);

        if (targetSubLevel instanceof ServerSubLevel) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) targetSubLevel;
            final double force = player.getAttributeValue(net.minecraft.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            final org.joml.Vector3d impulse = this.hitDirection.normalize(new org.joml.Vector3d()).mul(force);
            final dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle handle =
                dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle.of(serverSubLevel);
            if (handle != null) {
                handle.applyImpulseAtPoint(this.hitPosition, impulse);
            }
        }

        final SubLevel standingSubLevel = (SubLevel) Sable.HELPER.getTrackingSubLevel(player);
        if (standingSubLevel != null && targetSubLevel != standingSubLevel
            && standingSubLevel instanceof ServerSubLevel
            && player instanceof dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension) {
            final ServerSubLevel serverStandingSubLevel = (ServerSubLevel) standingSubLevel;
            final dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension freezeExtension =
                (dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension) player;
            freezeExtension.sable$freezeTo(serverStandingSubLevel.getUniqueId(),
                serverStandingSubLevel.logicalPose().transformPositionInverse(
                    new org.joml.Vector3d(player.getX(), player.getY(), player.getZ())));
            foundry.veil.api.network.VeilPacketManager.player(player).sendPacket(
                new ClientboundFreezePlayerPacket(serverStandingSubLevel.getUniqueId(),
                    freezeExtension.sable$getFrozenToSubLevelAnchor()));
        }
    }
}
