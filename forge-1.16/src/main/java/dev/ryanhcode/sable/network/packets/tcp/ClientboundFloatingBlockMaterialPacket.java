package dev.ryanhcode.sable.network.packets.tcp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.physics.config.FloatingBlockMaterialDataHandler;
import dev.ryanhcode.sable.physics.floating_block.FloatingBlockMaterial;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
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

    // 1.16.5: ResourceLocation.STREAM_CODEC does not exist; use PacketBuffer#writeResourceLocation/readResourceLocation.
    // 1.16.5: FloatingBlockMaterial.STREAM_CODEC is backed by the local StreamCodec shim.
    public static final StreamCodec<PacketBuffer, ClientboundFloatingBlockMaterialPacket> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeResourceLocation(value.name);
                FloatingBlockMaterial.STREAM_CODEC.encode(buf, value.material);
            },
            buf -> new ClientboundFloatingBlockMaterialPacket(
                    buf.readResourceLocation(),
                    FloatingBlockMaterial.STREAM_CODEC.decode(buf)
            )
    );

    @Override
    public void encode(final PacketBuffer buf) {
        CODEC.encode(buf, this);
    }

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
