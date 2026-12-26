package dev.ryanhcode.sable.mixin.water_occlusion;

import dev.ryanhcode.sable.mixinterface.water_occlusion.CameraWaterOcclusionExtension;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ActiveRenderInfo.class)
public class CameraMixin implements CameraWaterOcclusionExtension {

    @Shadow(aliases = {"field_216792_d"})
    private Vector3d position;

    @Shadow(aliases = {"field_216790_b"})
    private IBlockReader level;

    @Unique
    private boolean sable$ignoreOcclusion = false;

    @Inject(method = "getFluidInCamera", at = @At("RETURN"), cancellable = true)
    public void sable$getFluidInCamera(final CallbackInfoReturnable<FluidState> cir) {
        if (this.sable$ignoreOcclusion) {
            return;
        }

        FluidState state = cir.getReturnValue();
        if (state.is(FluidTags.WATER) || state.is(FluidTags.LAVA)) {
            final boolean occluded = this.sable$isOccluded();

            if (occluded) {
                cir.setReturnValue(Fluids.EMPTY.defaultFluidState());
            }
        }
    }

    @Override
    public void sable$setIgnoreOcclusion(final boolean ignore) {
        this.sable$ignoreOcclusion = ignore;
    }

    @Override
    public boolean sable$isIgnoreOcclusion() {
        return this.sable$ignoreOcclusion;
    }

    @Override
    public boolean sable$isOccluded() {
        if (!(this.level instanceof World)) {
            return false;
        }

        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer((World) this.level);

        if (container == null)
            return false;

        return container.isOccluded(this.position);
    }
}