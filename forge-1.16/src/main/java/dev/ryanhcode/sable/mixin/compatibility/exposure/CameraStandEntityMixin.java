package dev.ryanhcode.sable.mixin.compatibility.exposure;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import io.github.mortuusars.exposure.world.entity.CameraStandEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CameraStandEntity.class)
public abstract class CameraStandEntityMixin extends Entity {

	public CameraStandEntityMixin(final EntityType<?> entityType, final World level) {
		super(entityType, level);
	}

	@Override
	public Vector3d getEyePosition(final float f) {
		return Sable.HELPER.projectOutOfSubLevel(this.level(), super.getEyePosition(f));
	}

	@WrapOperation(method = "isInInteractionRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getEyePosition()Lnet/minecraft/world/phys/Vector3d;"))
	private Vector3d sable$isInInteractionRange(final LivingEntity instance, final Operation<Vector3d> original) {
		final SubLevel subLevel = Sable.HELPER.getContaining(this);
		if (subLevel != null) {
			return subLevel.logicalPose().transformPositionInverse(instance.getEyePosition());
		}
		return original.call(instance);
	}
}