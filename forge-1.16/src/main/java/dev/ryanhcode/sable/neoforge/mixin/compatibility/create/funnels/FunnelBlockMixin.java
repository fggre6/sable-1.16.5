package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.funnels;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes a Funnel check in Create to take into account sub-levels
 */
@Mixin(FunnelBlock.class)
public class FunnelBlockMixin {

    @Redirect(method = "entityInside",
            at = @At(value = "INVOKE",
                    target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vector3i;)Lnet/minecraft/world/phys/Vector3d;"),
            remap = false)
    private Vector3d sable$projectFunnelPos(final Vector3i pos, @Local(argsOnly = true) final World level) {
        return JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(level, JOMLConversion.atCenterOf(pos)));
    }

}