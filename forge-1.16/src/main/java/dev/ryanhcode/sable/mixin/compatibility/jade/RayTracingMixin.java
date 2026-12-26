package dev.ryanhcode.sable.mixin.compatibility.jade;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import snownee.jade.overlay.RayTracing;

import java.util.Optional;

@Mixin(RayTracing.class)
public class RayTracingMixin {

	@WrapOperation(method = "getEntityHitResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AxisAlignedBB;clip(Lnet/minecraft/world/phys/Vector3d;Lnet/minecraft/world/phys/Vector3d;)Ljava/util/Optional;"))
	private static Optional<Vector3d> sable$clip(final AxisAlignedBB aabb, Vector3d start, Vector3d end, final Operation<Optional<Vector3d>> original, @Local(argsOnly = true) final World worldIn) {
		final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(worldIn, aabb.getCenter());
		if(subLevel != null) {
            final Pose3dc renderPose = subLevel.renderPose();
            start = renderPose.transformPositionInverse(start);
			end = renderPose.transformPositionInverse(end);
			return aabb.clip(start, end);
		}

		return original.call(aabb, start, end);
	}

	@WrapOperation(method = "getEntityHitResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceToSqr(Lnet/minecraft/world/phys/Vector3d;)D"))
	private static double sable$distanceToSqr(final Vector3d instance, final Vector3d vec3, final Operation<Double> original, @Local(argsOnly = true) final World worldIn) {
		return original.call(instance, Sable.HELPER.projectOutOfSubLevel(worldIn, vec3));
	}

}