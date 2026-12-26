package dev.ryanhcode.sable.mixin.plot.lighting;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import net.minecraft.client.renderer.chunk.ChunkRenderCache;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 1.16.5 counterpart of the 1.21 RenderChunkRegionMixin.
 * RenderChunkRegion does not exist in 1.16.5; the IBlockDisplayReader used for chunk
 * rendering is ChunkRenderCache, which inherits getBrightness/getRawBrightness from
 * IBlockDisplayReader (patched by BlockAndTintGetterMixin) and exposes the world as level.
 */
@Mixin(ChunkRenderCache.class)
public class RenderChunkRegionMixin implements SubLevelContainerHolder {

    @Shadow(aliases = {"field_212408_i"}) @Final protected World level;

    @Override
    public SubLevelContainer sable$getPlotContainer() {
        return SubLevelContainer.getContainer(this.level);
    }
}
