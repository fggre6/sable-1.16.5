package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.wand_of_symmetry;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.equipment.symmetryWand.SymmetryHandler;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.util.SublevelRenderOffsetHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SymmetryHandler.class)
public class SymmetryHandlerMixin {
    @Redirect(method = "onRenderWorld", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V", ordinal = 0))
    private static void accountForSublevels(final PoseStack instance, final double f, final double g, final double h,
                                            final @Local(name = "pos") BlockPos pos) {
        SublevelRenderOffsetHelper.posePlotToProjected(Sable.HELPER.getContainingClient(pos), instance);
        final Vector3d translation = SublevelRenderOffsetHelper.translation(Vector3d.atLowerCornerOf(pos));

        instance.translate(f - translation.x, g - translation.y, h - translation.z);
    }
}