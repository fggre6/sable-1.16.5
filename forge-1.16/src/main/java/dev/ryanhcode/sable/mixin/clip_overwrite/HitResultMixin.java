package dev.ryanhcode.sable.mixin.clip_overwrite;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(RayTraceResult.class)
public class HitResultMixin {

    @Shadow @Final protected Vector3d location;

    /**
     * @author RyanH
     * @reason Use the entity distance squared function instead of a manual one
     */
    @Overwrite(aliases = {"func_237486_a_"})
    public double distanceTo(final Entity entity) {
        // `distanceTo` is a misleading name, as the original method calculates the distance *squared*
        return entity.distanceToSqr(this.location);
    }
}