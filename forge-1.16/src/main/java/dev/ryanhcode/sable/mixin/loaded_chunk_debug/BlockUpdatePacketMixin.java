package dev.ryanhcode.sable.mixin.loaded_chunk_debug;

import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugLevelChunkExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.play.IClientPlayNetHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.play.server.SChangeBlockPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SChangeBlockPacket.class)
public class BlockUpdatePacketMixin {

    @Shadow(aliases = {"field_179828_a"})
    private BlockPos pos;

    @Inject(at = @At("HEAD"), method = "handle(Lnet/minecraft/client/network/play/IClientPlayNetHandler;)V")
    public void preHandle(final IClientPlayNetHandler pHandler, final CallbackInfo ci) {
        final ClientWorld level = Minecraft.getInstance().level;
        if (level != null) {
            // 1.16.5: SectionPos#blockToSectionCoord replaces SECTION_BITS; getChunk takes 4 args.
            final Chunk chunk = level.getChunkSource().getChunk(
                    SectionPos.blockToSectionCoord(this.pos.getX()),
                    SectionPos.blockToSectionCoord(this.pos.getZ()),
                    ChunkStatus.FULL,
                    false
            );
            if (chunk instanceof DebugLevelChunkExtension) {
                final DebugLevelChunkExtension ext = (DebugLevelChunkExtension) chunk;
                ext.sable$setUpdated();
            }
        }
    }
}
