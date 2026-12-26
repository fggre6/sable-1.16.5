package dev.ryanhcode.sable.mixin.loaded_chunk_debug;

import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugLevelChunkExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.client.network.play.IClientPlayNetHandler;
import net.minecraft.network.play.server.SChangeBlockPacket;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SChangeBlockPacket.class)
public class BlockUpdatePacketMixin {

    @Shadow
    @Final
    private BlockPos pos;

    @Inject(at = @At("HEAD"), method = "handle(Lnet/minecraft/network/protocol/game/IClientPlayNetHandler;)V")
    public void preHandle(final IClientPlayNetHandler pHandler, final CallbackInfo ci) {
        final ClientWorld level = Minecraft.getInstance().level;
        if (level != null) {
            final Chunk chunk = level.getChunkSource().getChunk(
                    this.pos.getX() >> SectionPos.SECTION_BITS,
                    this.pos.getZ() >> SectionPos.SECTION_BITS,
                    false
            );
            if (chunk instanceof DebugLevelChunkExtension) {
                final DebugLevelChunkExtension ext = (DebugLevelChunkExtension) chunk;
                ext.sable$setUpdated();
            }
        }
    }
}