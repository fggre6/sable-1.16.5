package dev.ryanhcode.sable.mixin.sculk_vibrations;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.BlockPositionSource;
import net.minecraft.util.PositionSource;
import net.minecraft.util.vibrations.VibrationInfo;
import net.minecraft.util.vibrations.VibrationSystem;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(VibrationSystem.Ticker.class)
public interface VibrationSystemTickerMixin {

    @WrapOperation(method = "receiveVibration", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gameevent/vibrations/VibrationInfo;pos()Lnet/minecraft/world/phys/Vector3d;"))
    private static Vector3d sable$useGlobalPos(final VibrationInfo instance, final Operation<Vector3d> original, @Local(argsOnly = true) final ServerWorld level) {
        return Sable.HELPER.projectOutOfSubLevel(level, original.call(instance));
    }

    @WrapOperation(method = {"receiveVibration", "lambda$trySelectAndScheduleVibration$0", "method_51408", "tryReloadVibrationParticle"}, expect = 3, require = 3,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gameevent/vibrations/VibrationSystem$User;getPositionSource()Lnet/minecraft/world/level/gameevent/PositionSource;"))
    private static PositionSource sable$useGlobalDestPos(final VibrationSystem.User instance, final Operation<PositionSource> original, @Local(argsOnly = true) final ServerWorld level) {
        final PositionSource origSource = original.call(instance);
        final Optional<Vector3d> optPos = origSource.getPosition(level);
        if (optPos.isPresent()) {
            return new BlockPositionSource(BlockPos.containing(Sable.HELPER.projectOutOfSubLevel(level, optPos.get())));
        }
        return origSource;
    }
}