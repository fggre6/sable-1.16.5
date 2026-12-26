package dev.ryanhcode.sable.mixin.game_test;

import org.spongepowered.asm.mixin.Mixin;

// Game test framework (net.minecraft.test) does not exist in Minecraft 1.16.5.
// This mixin is disabled for the 1.16.5 build.
@Mixin(Object.class)
public abstract class StructureUtilsMixin {
}
