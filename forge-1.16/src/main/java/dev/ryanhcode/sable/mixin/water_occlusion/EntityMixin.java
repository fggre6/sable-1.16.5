package dev.ryanhcode.sable.mixin.water_occlusion;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tags.ITag;
import net.minecraft.entity.Entity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow(aliases = {"func_213303_ch"})
    public abstract Vector3d position();

    @Shadow(aliases = {"func_174813_aQ"})
    public abstract AxisAlignedBB getBoundingBox();

    @Shadow(aliases = {"func_226277_ct_"}) public abstract double getX();

    @Shadow(aliases = {"func_226280_cw_"}) public abstract double getEyeY();

    @Shadow(aliases = {"func_226281_cx_"}) public abstract double getZ();

    @Inject(method = "updateFluidHeightAndDoFluidPushing", at = @At("HEAD"), cancellable = true)
    public void sable$updateFluidHeightAndDoFluidPushing(final ITag<Fluid> tag, final double d, final CallbackInfoReturnable<Boolean> cir) {
        final boolean occluded = this.sable$isOccluded();

        if (occluded) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private boolean sable$isOccluded() {
        final WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(((Entity)(Object)this).level);

        if (container == null)
            return false;

        return container.isOccluded(this.getBoundingBox().getCenter()) ||
                container.isOccluded(this.position());
    }

    @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setSwimming(Z)V"))
    public void sable$inWaterCheck(final Entity instance, final boolean swimming, final Operation<Void> original) {
        if (swimming && this.sable$isOccluded()) {
            original.call(instance, false);
            return;
        }

        original.call(instance, swimming);
    }
}