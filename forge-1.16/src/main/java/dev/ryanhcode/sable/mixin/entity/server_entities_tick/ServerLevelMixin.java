package dev.ryanhcode.sable.mixin.entity.server_entities_tick;

import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Note: DistanceManager doesn't exist in 1.16.5.
 * Distance management is handled differently in 1.16.5 (via ChunkManager/ServerChunkProvider).
 * This mixin is emptied out for 1.16.5 compatibility.
 */
@Mixin(ServerWorld.class)
public class ServerLevelMixin {
}
