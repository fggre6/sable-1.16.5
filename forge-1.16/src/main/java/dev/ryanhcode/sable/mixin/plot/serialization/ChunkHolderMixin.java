package dev.ryanhcode.sable.mixin.plot.serialization;

import dev.ryanhcode.sable.mixinterface.plot.serialization.ChunkMapExtension;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.server.ChunkHolder;
import net.minecraft.world.server.ChunkManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16.5 equivalent of ChunkMap#onFullChunkStatusChange.
 * <p>
 * 1.16.5 computes chunk full status inside {@link ChunkHolder#updateFutures(ChunkManager)},
 * which is called by {@code TicketManager#runAllUpdates} whenever ticket levels are processed.
 */
@Mixin(ChunkHolder.class)
public class ChunkHolderMixin {

    @Shadow(aliases = {"field_219319_n"})
    @Final
    private ChunkPos pos;

    @Shadow(aliases = {"field_219317_l"})
    private int ticketLevel;

    @Shadow(aliases = {"field_219316_k"})
    private int oldTicketLevel;

    @Inject(method = "updateFutures", at = @At("HEAD"))
    private void sable$onFullChunkStatusChange(final ChunkManager chunkManager, final CallbackInfo ci) {
        final ChunkHolder.LocationType oldStatus = ChunkHolder.getFullChunkStatus(this.oldTicketLevel);
        final ChunkHolder.LocationType newStatus = ChunkHolder.getFullChunkStatus(this.ticketLevel);

        if (oldStatus == newStatus) {
            return;
        }

        if (chunkManager instanceof ChunkMapExtension) {
            ((ChunkMapExtension) chunkManager).sable$onFullChunkStatusChange(this.pos, newStatus);
        }
    }
}
