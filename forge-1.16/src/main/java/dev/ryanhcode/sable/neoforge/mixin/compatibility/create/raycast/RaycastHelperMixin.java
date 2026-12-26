package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.raycast;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.utility.RaycastHelper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

import static dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.raycasts.SableRaycastHelper.rayCastUntilWithSublevels;

/**
 * Fixes Create's {@link RaycastHelper} to take into account sub-levels in raycasts
 */
@Mixin(RaycastHelper.class)
public class RaycastHelperMixin {


    @Redirect(method = "getTraceTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/org.joml.Vector3d;add(DDD)Lnet/minecraft/world/phys/org.joml.Vector3d;"))
    private static org.joml.Vector3d sable$rotateWithSublevels(final org.joml.Vector3d instance, final double pX, final double pY, final double pZ, @Local(argsOnly = true) final Player player) {
        org.joml.Vector3d resultTarget = new org.joml.Vector3d(pX, pY, pZ);

        final Entity vehicle = player.getVehicle();
        if (vehicle != null) {
            final SubLevel vehicleSubLevel = Sable.HELPER.getContaining(player.level(), vehicle.position());

            // Rotate the target if the player is in a vehicle
            if (vehicleSubLevel != null) {
                final org.joml.Vector3d vec = JOMLConversion.toJOML(resultTarget);

                vehicleSubLevel.logicalPose().orientation().transform(vec);
                resultTarget = JOMLConversion.toMojang(vec);
            }
        }

        return instance.add(resultTarget);
    }

    @Inject(method = "rayTraceUntil(Lnet/minecraft/world/entity/player/Player;DLjava/util/function/Predicate;)Lcom/simibubi/create/foundation/utility/RaycastHelper$PredicateTraceResult;",
            at = @At(value = "HEAD"),
            remap = false, cancellable = true)
    private static void sable$rayTraceSublevels(final Player playerIn, final double range, final Predicate<BlockPos> predicate, final CallbackInfoReturnable<RaycastHelper.PredicateTraceResult> cir) {
        final org.joml.Vector3d start = playerIn.getEyePosition();
        final org.joml.Vector3d end = RaycastHelper.getTraceTarget(playerIn, range, start);

        cir.setReturnValue(rayCastUntilWithSublevels(playerIn.level(), start, end, predicate));
    }
}