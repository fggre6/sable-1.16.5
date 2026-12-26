package dev.ryanhcode.sable.mixin.sublevel_render;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(ChunkRenderDispatcher.ChunkRender.class)
public interface RenderSectionAccessor {

    @Accessor
    Set<TileEntity> getGlobalBlockEntities();
}
