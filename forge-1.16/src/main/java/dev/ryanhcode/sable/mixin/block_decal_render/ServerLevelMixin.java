package dev.ryanhcode.sable.mixin.block_decal_render;

import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.16.5 safe degradation:
 * Upstream modified a hardcoded 1024.0 distance check inside {@code ServerWorld#destroyBlockProgress},
 * which does not exist in 1.16.5 (block destruction progress is tracked client-side in
 * {@code WorldRenderer#destroyBlockProgress} and {@code ChunkMap#broadcastChunkChanges}).
 * The equivalent render-distance override is applied in {@code block_decal_render.LevelRendererMixin}.
 */
@Mixin(ServerWorld.class)
public class ServerLevelMixin {
}
