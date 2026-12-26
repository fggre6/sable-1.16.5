package dev.ryanhcode.sable.mixin.compatibility.vista;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import net.mehvahdjukaar.vista.common.view_finder.ViewFinderAccess;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ViewFinderAccess.Block.class)
public class ViewFinderAccessMixin {

    @WrapOperation(method = "stillValid", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distToCenterSqr(Lnet/minecraft/core/Vector3d;)D"))
    private static double sable$distToCenterSqr(final BlockPos instance, final Vector3d position, final Operation<Double> original, @Local(argsOnly = true) final Player player) {
        return Sable.HELPER.distanceSquaredWithSubLevels(player.level(), position, instance.getX() + 0.5, instance.getY() + 0.5, instance.getZ() + 0.5);
    }
}