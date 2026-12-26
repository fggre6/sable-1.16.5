package dev.ryanhcode.sable.mixin.plot;

import net.minecraft.world.server.ServerChunkProvider;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Makes the chunk access methods in server chunk caches use the plot system.
 */
@Mixin(ServerChunkProvider.class)
public class ServerChunkCacheMixin {
}
