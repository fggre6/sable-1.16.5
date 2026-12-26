package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.turntable;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.turntable.TurntableBlock;
import com.simibubi.create.content.kinetics.turntable.TurntableBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TurntableBlock.class)
public class TurntableBlockMixin {

    @Redirect(method = "lambda$entityInside$0", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vector3i;)Lnet/minecraft/world/phys/Vector3d;"))
    private static Vector3d sable$fixPos(final Vector3i pos, @Local(argsOnly = true) final TurntableBlockEntity be) {
        final World level = be.getLevel();
        return JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(level, JOMLConversion.atCenterOf(pos)));
    }

    @Redirect(method = "entityInside", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getY()I"))
    private int sable$fixPosY(final BlockPos instance, @Local(argsOnly = true) final World level) {
        return (int) Sable.HELPER.projectOutOfSubLevel(level, JOMLConversion.atLowerCornerOf(instance)).y;
    }
}