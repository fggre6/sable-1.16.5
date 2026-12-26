package foundry.veil.api.network;

import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Veil shim - IPacket manager backed by Forge SimpleChannel for 1.16.5.
 */
public class VeilPacketManager {

    private static VeilPacketManager serverInstance;

    private final SimpleChannel channel;
    private int packetId = 0;

    private VeilPacketManager(String modId, String version) {
        this.channel = NetworkRegistry.ChannelBuilder
                .named(new ResourceLocation(modId, "main"))
                .clientAcceptedVersions(s -> s.equals(version) || s.equals(NetworkRegistry.ABSENT))
                .serverAcceptedVersions(s -> s.equals(version) || s.equals(NetworkRegistry.ABSENT))
                .networkProtocolVersion(() -> version)
                .simpleChannel();
    }

    public static VeilPacketManager create(String modId, String version) {
        return new VeilPacketManager(modId, version);
    }

    public static VeilPacketManager server() {
        return serverInstance;
    }

    public static void setServer(VeilPacketManager manager) {
        serverInstance = manager;
    }

    public static PacketSink player(ServerPlayerEntity player) {
        return packet -> {
            if (serverInstance != null) {
                serverInstance.channel.send(PacketDistributor.PLAYER.with(() -> player), (VeilPacket) packet);
            }
        };
    }

    public SimpleChannel getChannel() {
        return channel;
    }

    public int nextId() {
        return packetId++;
    }

    /**
     * Register a clientbound packet.
     */
    public <T extends VeilPacket> void registerClientbound(
            Class<T> type,
            Function<PacketBuffer, T> decoder,
            final BiConsumer<T, PacketContext> handler) {
        channel.registerMessage(nextId(), type,
                (packet, buf) -> packet.encode(buf),
                decoder::apply,
                (packet, ctx) -> {
                    NetworkEvent.Context context = ctx.get();
                    // Must run on main thread - Minecraft client state is not thread-safe
                    context.enqueueWork(() -> {
                        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("NET",
                                "Clientbound packet received: type=%s, sender=%s",
                                type.getSimpleName(), context.getSender());
                        PacketContext packetContext = new PacketContext() {
                            @Override
                            public net.minecraft.world.World level() {
                                return net.minecraft.client.Minecraft.getInstance().level;
                            }

                            @Override
                            public net.minecraft.entity.player.PlayerEntity player() {
                                return net.minecraft.client.Minecraft.getInstance().player;
                            }

                            @Override
                            public boolean isClientSide() {
                                return true;
                            }
                        };
                        handler.accept(packet, packetContext);
                    });
                    context.setPacketHandled(true);
                });
    }

    /**
     * Register a serverbound packet.
     */
    public <T extends VeilPacket> void registerServerbound(
            Class<T> type,
            Function<PacketBuffer, T> decoder,
            final BiConsumer<T, PacketContext> handler) {
        channel.registerMessage(nextId(), type,
                (packet, buf) -> packet.encode(buf),
                decoder::apply,
                (packet, ctx) -> {
                    NetworkEvent.Context context = ctx.get();
                    context.enqueueWork(() -> {
                        PacketContext packetContext = new PacketContext() {
                            @Override
                            public net.minecraft.world.World level() {
                                ServerPlayerEntity sender = context.getSender();
                                return sender != null ? (net.minecraft.world.server.ServerWorld) sender.level : null;
                            }

                            @Override
                            public net.minecraft.entity.player.PlayerEntity player() {
                                return context.getSender();
                            }

                            @Override
                            public boolean isClientSide() {
                                return false;
                            }
                        };
                        handler.accept(packet, packetContext);
                    });
                    context.setPacketHandled(true);
                });
    }

    @FunctionalInterface
    public interface PacketSink {
        void sendPacket(VeilPacket packet);

        default void sendPacket(VeilPacket... packets) {
            for (VeilPacket packet : packets) {
                sendPacket(packet);
            }
        }
    }

    public void sendToPlayer(ServerPlayerEntity player, VeilPacket packet) {
        channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public void sendToAll(VeilPacket packet) {
        channel.send(PacketDistributor.ALL.noArg(), packet);
    }

    public void sendToServer(VeilPacket packet) {
        channel.sendToServer(packet);
    }
}