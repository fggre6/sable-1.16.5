package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.packet_mixin;

import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.packet_mixin.PacketActuallyInSubLevelExtension;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SEntityPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SEntityPacket.RelativeMovePacket.class)
public class ClientboundMoveEntityPacketPosMixin implements PacketActuallyInSubLevelExtension {
    /**
     * If the entity is actually in a sub-level, and not just networked aside one
     */
    @Unique
    private boolean sable$actuallyInSubLevel;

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

    @Inject(method = "read", at = @At("RETURN"))
private void sable$readActuallyInSubLevel(final PacketBuffer friendlyByteBuf, final CallbackInfo ci) {
    ((PacketActuallyInSubLevelExtension) this).sable$setActuallyInSubLevel(friendlyByteBuf.readBoolean());
}

}