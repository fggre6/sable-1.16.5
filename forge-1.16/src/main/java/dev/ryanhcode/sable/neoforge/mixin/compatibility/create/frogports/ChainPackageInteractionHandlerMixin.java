package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.frogports;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorPackage;
import com.simibubi.create.content.kinetics.chainConveyor.ChainPackageInteractionHandler;
import com.simibubi.create.foundation.utility.RaycastHelper;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChainPackageInteractionHandler.class)
public class ChainPackageInteractionHandlerMixin {

    @Redirect(method = "lambda$onUse$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getEyePosition()Lnet/minecraft/world/phys/Vector3d;"))
    private static Vector3d sable$getTraceOrigin(final LocalPlayer instance, @Local(argsOnly = true) final ChainConveyorPackage.ChainConveyorPackagePhysicsData data) {
        Vector3d origin = instance.getEyePosition();

        final SubLevel subLevel = Sable.HELPER.getContainingClient(data.targetPos);
        if (subLevel != null) {
            origin = subLevel.logicalPose().transformPositionInverse(origin);
        }

        return origin;
    }

    @Redirect(method = "lambda$onUse$0", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/utility/RaycastHelper;getTraceTarget(Lnet/minecraft/world/entity/player/Player;DLnet/minecraft/world/phys/Vector3d;)Lnet/minecraft/world/phys/Vector3d;"))
    private static Vector3d sable$getTraceTarget(final Player playerIn, final double range, final Vector3d from, @Local(argsOnly = true) final ChainConveyorPackage.ChainConveyorPackagePhysicsData data) {
        Vector3d target = RaycastHelper.getTraceTarget(playerIn, range, playerIn.getEyePosition());

        final SubLevel subLevel = Sable.HELPER.getContainingClient(data.targetPos);
        if (subLevel != null) {
            target = subLevel.logicalPose().transformPositionInverse(target);
        }

        return target;
    }

}