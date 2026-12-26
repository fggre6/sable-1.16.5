package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.nozzle.block_entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.fan.NozzleBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.NozzleBlockEntityExtension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.particles.ParticleOptions;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NozzleBlockEntity.class)
public abstract class NozzleBEFixesMixin extends SmartBlockEntity {

	public NozzleBEFixesMixin(final TileEntityType<?> type, final BlockPos pos, final BlockState state) {
		super(type, pos, state);
	}

	@Redirect(remap = false, method = "tick", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vector3i;)Lnet/minecraft/world/phys/Vector3d;"))
	public Vector3d sable$nozzlePosition(final Vector3i pos) {
		return JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(this.getLevel(), JOMLConversion.atCenterOf(pos)));
	}

	@Redirect(remap = false, method = "lazyTick", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vector3i;)Lnet/minecraft/world/phys/Vector3d;"))
	public Vector3d sable$nozzlePositionLazy(final Vector3i pos) {
		return JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(this.getLevel(), JOMLConversion.atCenterOf(pos)));
	}

	@Redirect(method = "canSee", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vector3i;)Lnet/minecraft/world/phys/Vector3d;"), remap = false)
	private Vector3d sable$projectCenter(final Vector3i pos) {
		return JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(this.getLevel(), JOMLConversion.atCenterOf(pos)));
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/MathHelper;clamp(III)I"))
	public int sable$clampParticlesMore(final int value, final int min, final int max, final Operation<Integer> original) {
		return original.call(value, 3, max);
	}

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/World;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
	public void sable$checkDirection(final World instance, final ParticleOptions particleOptions, final double x, final double y, final double z, final double mx, final double my, final double mz, @Local(ordinal = 0) final Vector3d origin, @Local(ordinal = 1) final Vector3d start) {
		final Vector3d direction = start.subtract(origin).normalize();

		final Direction nearest = Direction.getNearest(direction.x, direction.y, direction.z);
		if (!((NozzleBlockEntityExtension) this).sable$getValidDirections().contains(nearest)) {
			return;
		}

		instance.addParticle(particleOptions, x, y, z, mx, my, mz);
	}
}