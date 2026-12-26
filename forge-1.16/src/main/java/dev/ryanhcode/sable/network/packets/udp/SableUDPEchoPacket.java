package dev.ryanhcode.sable.network.packets.udp;

import dev.ryanhcode.sable.network.udp.SableUDPPacket;
import dev.ryanhcode.sable.network.udp.SableUDPPacketType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.StringTextComponent;
import dev.ryanhcode.sable.network.StreamCodec;
import net.minecraft.world.World;

public class SableUDPEchoPacket implements SableUDPPacket  {
    private final String text;

    public SableUDPEchoPacket(String text) {
        this.text = text;
    }

    public String text() { return this.text; }

    public static final StreamCodec<PacketBuffer, SableUDPEchoPacket> CODEC = StreamCodec.of((buf, value) -> buf.writeUtf(value.text), buf -> new SableUDPEchoPacket(buf.readUtf()));

    @Override
    public SableUDPPacketType getType() {
        return SableUDPPacketType.PING;
    }

    @Override
    public void handleClient(final World level) {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.displayClientMessage(new StringTextComponent("Received UDP Test Ping: " + this.text), false);
        }
    }
}
