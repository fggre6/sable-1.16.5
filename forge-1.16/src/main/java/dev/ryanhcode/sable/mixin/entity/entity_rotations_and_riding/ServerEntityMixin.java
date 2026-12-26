package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import net.minecraft.world.server.ChunkManager;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.16.5 safe degradation:
 * Upstream targeted {@code ChunkManager.EntityTracker#sendChanges} and its {@code lastPassengers}
 * field, neither of which exists in 1.16.5 (the tracker only has {@code entity}, {@code lastSectionPos}
 * and {@code seenBy}, and updates players through {@code updatePlayers(List)}).
 * Kept as an empty mixin so it remains safely registerable without crashing mixin application.
 */
@Mixin(ChunkManager.EntityTracker.class)
public abstract class ServerEntityMixin {
}
