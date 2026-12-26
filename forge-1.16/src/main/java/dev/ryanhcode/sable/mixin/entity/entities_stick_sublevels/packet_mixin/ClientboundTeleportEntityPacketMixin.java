package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.packet_mixin;

import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.packet_mixin.PacketActuallyInSubLevelExtension;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SEntityTeleportPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SEntityTeleportPacket.class)
public class ClientboundTeleportEntityPacketMixin implements PacketActuallyInSubLevelExtension {
    /**
     * If the entity is actually in a sub-level, and not just networked aside one
     */
    @Unique
    private boolean sable$actuallyInSubLevel;

    // 1.16.5: packets use read() method for deserialization, not constructor
    @Inject(method = "read", at = @At("RETURN"))
    private void sable$readActuallyInSubLevel(final PacketBuffer friendlyByteBuf, final CallbackInfo ci) {
        this.sable$setActuallyInSubLevel(friendlyByteBuf.readBoolean());
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void sable$writeActuallyInSubLevel(final PacketBuffer friendlyByteBuf, final CallbackInfo ci) {
        friendlyByteBuf.writeBoolean(this.sable$actuallyInSubLevel);
    }

    @Override
    public void sable$setActuallyInSubLevel(final boolean actuallyInSubLevel) {
        this.sable$actuallyInSubLevel = actuallyInSubLevel;
    }

    @Override
    public boolean sable$isActuallyInSubLevel() {
        return this.sable$actuallyInSubLevel;
    }
}