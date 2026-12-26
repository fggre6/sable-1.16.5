package dev.ryanhcode.sable.mixin.interaction_distance;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 1.16.5 safe degradation:
 * Upstream injected {@code PlayerEntity#blockInteractionRange}, {@code #canInteractWithBlock}
 * and {@code #canInteractWithEntity}, none of which exist in 1.16.5 (interaction distance
 * is checked in {@code ServerPlayNetHandler} / {@code PlayerController} via hardcoded constants).
 * A reusable sub-level-aware reach helper is provided for callers instead of invalid injections.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerMixin {

    @Unique
    private boolean sable$canInteractWithSubLevel(final AxisAlignedBB bounds, final double range) {
        final Entity self = (Entity) (Object) this;
        final World level = self.level;
        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(level, JOMLConversion.toJOML(bounds.getCenter()));
        if (!(subLevelAccess instanceof SubLevel)) {
            return false;
        }
        final org.joml.Vector3d eyePos = subLevelAccess.logicalPose().transformPositionInverse(
                JOMLConversion.toJOML(self.getEyePosition(1.0F)));
        return bounds.distanceToSqr(JOMLConversion.toMojang(eyePos)) < range * range;
    }
}
