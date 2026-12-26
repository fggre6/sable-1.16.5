package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.effects;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.16.5 degraded: LivingEntity#checkFallDamage(double, boolean, BlockState, BlockPos)
 * already takes the landing BlockPos as a parameter and uses it directly for fall
 * particles (no LivingEntity#blockPosition() invocation to wrap as in 1.21).
 * Keeping the class as an empty @Mixin so the registration remains valid.
 */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
}