package dev.ryanhcode.sable.mixin.entity.server_entities_tick;

import net.minecraft.world.server.ChunkManager;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Note: ChunkMap.DistanceManager doesn't exist in 1.16.5.
 * Distance management is handled differently in 1.16.5 (via ChunkManager/ServerChunkProvider).
 * This mixin is emptied out for 1.16.5 compatibility.
 */
@Mixin(ChunkManager.class)
public class ChunkMapMixin {
}
