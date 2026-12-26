package dev.ryanhcode.sable.mixin.water_occlusion;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.particles.IParticleData;
import net.minecraft.world.World;
import net.minecraft.fluid.WaterFluid;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Don't spawn underwater particles in occluded areas
 */
@Mixin(WaterFluid.class)
public class WaterFluidMixin {

    @WrapOperation(method = "animateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;addParticle(Lnet/minecraft/particles/IParticleData;DDDDDD)V"))
    public void sable$addUnderwaterParticle(final World level, final IParticleData particleOptions, final double x, final double y, final double z, final double g, final double h, final double i, final Operation<Void> original) {
        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(level);

        if (container == null)
            return;

        final Vector3d pos = new Vector3d(x, y, z);
        if (container.isOccluded(pos)) {
            return;
        }

        original.call(level, particleOptions, x, y, z, g, h, i);
    }

}