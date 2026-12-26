package dev.ryanhcode.sable.mixin.sublevel_render;

import dev.ryanhcode.sable.sublevel.render.SubLevelRenderContext;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.IChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Redirects chunk access during sub-level render section compilation.
 * When SubLevelRenderContext is set, returns the plot's chunk instead of the main world's chunk.
 */
@Mixin(World.class)
public class WorldMixin {

    @Inject(method = "getChunk(IILnet/minecraft/world/chunk/ChunkStatus;Z)Lnet/minecraft/world/chunk/IChunk;",
            at = @At("HEAD"), cancellable = true)
    private void sable$redirectGetChunk(int x, int z, ChunkStatus status, boolean create, CallbackInfoReturnable<IChunk> cir) {
        final Chunk plotChunk = SubLevelRenderContext.getPlotChunk(x, z);
        if (plotChunk != null) {
            cir.setReturnValue(plotChunk);
        }
    }
}
