package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.physics.config.FloatingBlockMaterialDataHandler;
import dev.ryanhcode.sable.physics.floating_block.FloatingBlockMaterial;
import foundry.veil.api.network.handler.PacketContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import net.minecraft.util.ResourceLocation;

public class ClientboundFloatingBlockMaterialPacket implements SableTCPPacket  {
    private final ResourceLocation name;
    private final FloatingBlockMaterial material;

    public ClientboundFloatingBlockMaterialPacket(ResourceLocation name, FloatingBlockMaterial material) {
        this.name = name;
        this.material = material;
    }

    public ResourceLocation name() { return this.name; }

    public FloatingBlockMaterial material() { return this.material; }

    public static final CustomPacketPayload.Type<ClientboundFloatingBlockMaterialPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("floating_material"));

    public static final StreamCodec<ByteBuf, ClientboundFloatingBlockMaterialPacket> CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ClientboundFloatingBlockMaterialPacket::name,
            FloatingBlockMaterial.STREAM_CODEC, ClientboundFloatingBlockMaterialPacket::material,
            ClientboundFloatingBlockMaterialPacket::new
    );

    @Override
    public void handle(PacketContext context) {
        Minecraft.getInstance().execute(() -> {
            FloatingBlockMaterialDataHandler.addMaterial(this.name, this.material);
        });
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}