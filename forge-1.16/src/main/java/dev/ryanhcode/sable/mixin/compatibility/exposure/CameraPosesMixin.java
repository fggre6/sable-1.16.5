package dev.ryanhcode.sable.mixin.compatibility.exposure;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import io.github.mortuusars.exposure.client.animation.CameraPoses;
import io.github.mortuusars.exposure.world.entity.CameraStandEntity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CameraPoses.class)
public class CameraPosesMixin {

	@WrapOperation(method = "applyStand", at = @At(value = "INVOKE", target = "Lio/github/mortuusars/exposure/world/entity/CameraStandEntity;getEyePosition()Lnet/minecraft/world/phys/Vector3d;"))
	private Vector3d sable$applyStand(final CameraStandEntity instance, final Operation<Vector3d> original) {
		final Vector3d pos = original.call(instance);
		return Sable.HELPER.projectOutOfSubLevel(instance.level(), pos);
	}
}