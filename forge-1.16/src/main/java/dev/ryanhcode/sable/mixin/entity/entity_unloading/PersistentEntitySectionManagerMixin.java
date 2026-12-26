package dev.ryanhcode.sable.mixin.entity.entity_unloading;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Fix seats unloading on sub-levels
 * Note: PersistentEntitySectionManager and related classes don't exist in 1.16.5.
 * This mixin is emptied out for 1.16.5 compatibility.
 */
@Mixin(net.minecraft.world.server.ServerWorld.class)
public class PersistentEntitySectionManagerMixin {
}
