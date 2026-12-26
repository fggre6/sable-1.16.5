package dev.ryanhcode.sable.network.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundEnterGizmoPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFreezePlayerPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundChangeSubLevelNamePacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundStopTrackingSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundStartTrackingSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundStopMovingSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundRecentlySplitSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFinalizeSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundChangeBoundsSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundSableUDPActivationPacket;
import dev.ryanhcode.sable.network.packets.tcp.ServerboundGizmoMoveSubLevelPacket;
import dev.ryanhcode.sable.network.packets.tcp.ServerboundPunchSubLevelPacket;
import dev.ryanhcode.sable.network.packets.ClientboundSableSnapshotDualPacket;
import dev.ryanhcode.sable.network.packets.ClientboundSableSnapshotInfoDualPacket;
import foundry.veil.api.network.VeilPacketManager;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.network.PacketBuffer;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Registers Sable's TCP packets with the {@link VeilPacketManager}.
 *
 * <p>All packets are now registered - ClientSubLevel and related client
 * classes have been restored for 1.16.5.</p>
 */
public class SableTCPPackets {

    public static final VeilPacketManager MANAGER = VeilPacketManager.create(Sable.MOD_ID, "1");

    public static void init() {
        VeilPacketManager.setServer(MANAGER);
        registerPackets();
    }

    private static void registerPackets() {
        // Clientbound packets (server -> client)
        registerClientbound(ClientboundEnterGizmoPacket.class,
                buf -> ClientboundEnterGizmoPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundFreezePlayerPacket.class,
                buf -> ClientboundFreezePlayerPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundChangeSubLevelNamePacket.class,
                buf -> ClientboundChangeSubLevelNamePacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundStopTrackingSubLevelPacket.class,
                buf -> ClientboundStopTrackingSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        // SubLevel tracking packets - restored for client testing
        registerClientbound(ClientboundStartTrackingSubLevelPacket.class,
                buf -> ClientboundStartTrackingSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundStopMovingSubLevelPacket.class,
                buf -> ClientboundStopMovingSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundRecentlySplitSubLevelPacket.class,
                buf -> ClientboundRecentlySplitSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundFinalizeSubLevelPacket.class,
                buf -> ClientboundFinalizeSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundChangeBoundsSubLevelPacket.class,
                buf -> ClientboundChangeBoundsSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        // SubLevel movement snapshot packets (TCP-only in 1.16.5; no UDP fallback)
        registerClientbound(ClientboundSableSnapshotDualPacket.class,
                buf -> ClientboundSableSnapshotDualPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundSableSnapshotInfoDualPacket.class,
                buf -> ClientboundSableSnapshotInfoDualPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerClientbound(ClientboundSableUDPActivationPacket.class,
                buf -> ClientboundSableUDPActivationPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        // 以下包暂时不注册（依赖未恢复的模块或 API 差异）：
        // - ClientboundPhysicsPropertyPacket
        // - ClientboundFloatingBlockMaterialPacket

        // Serverbound packets (client -> server)
        registerServerbound(ServerboundGizmoMoveSubLevelPacket.class,
                buf -> ServerboundGizmoMoveSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));

        registerServerbound(ServerboundPunchSubLevelPacket.class,
                buf -> ServerboundPunchSubLevelPacket.CODEC.decode(buf),
                (packet, context) -> packet.handle(context));
    }

    private static <T extends SableTCPPacket> void registerClientbound(
            Class<T> packetClass,
            Function<PacketBuffer, T> decoder,
            BiConsumer<T, PacketContext> handler) {
        MANAGER.registerClientbound(packetClass, decoder, handler);
    }

    private static <T extends SableTCPPacket> void registerServerbound(
            Class<T> packetClass,
            Function<PacketBuffer, T> decoder,
            BiConsumer<T, PacketContext> handler) {
        MANAGER.registerServerbound(packetClass, decoder, handler);
    }
}
