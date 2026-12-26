package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.render_fixes;

import net.createmod.catnip.outliner.ChasingAABBOutline;
import net.minecraft.util.math.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChasingAABBOutline.class)
public class ChasingAABBOutlinerMixin {

    @Inject(method = "interpolateBBs", at = @At("HEAD"), remap = false, cancellable = true)
    private static void sable$bbDistanceCheck(final AxisAlignedBB current, final AxisAlignedBB target, final float pt, final CallbackInfoReturnable<AxisAlignedBB> cir) {
        if (current.getCenter().distanceTo(target.getCenter()) > 100)
            cir.setReturnValue(target);
    }
}