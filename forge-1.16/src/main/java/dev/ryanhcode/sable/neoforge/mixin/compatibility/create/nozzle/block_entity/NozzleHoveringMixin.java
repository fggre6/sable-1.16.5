package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.nozzle.block_entity;

import com.simibubi.create.content.kinetics.fan.NozzleBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.nozzles.NozzleHoveringHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.createmod.catnip.data.Couple;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;import net.minecraft.util.math.shapes.ISelectionContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(NozzleBlockEntity.class)
public abstract class NozzleHoveringMixin extends SmartBlockEntity implements BlockEntitySubLevelActor {

	@Shadow private boolean pushing;
	@Shadow private float range;
	@Unique
	private List<Couple<org.joml.Vector3d>> sable$rayPoints = null;

	public NozzleHoveringMixin(final TileEntityType<?> type, final BlockPos pos, final BlockState state) {
		super(type, pos, state);
	}

	@Inject(method = "<init>",  at = @At("TAIL"))
	public void sable$generateRays(final TileEntityType type, final BlockPos pos, final BlockState state, final CallbackInfo ci) {
        this.sable$rayPoints = NozzleHoveringHelper.gatherRaycastPoints(state);
	}

	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
	private void addPhysicsParticles(final CallbackInfo ci) {
        final ActiveSableCompanion helper = Sable.HELPER;
        if (helper.getContaining(this) != null && this.pushing) {
			final org.joml.Vector3d blockCorner = org.joml.Vector3d.atLowerCornerOf(this.getBlockPos());
			final Couple<org.joml.Vector3d> ray = this.sable$rayPoints.get(this.level.random.nextInt(this.sable$rayPoints.size()));
			final org.joml.Vector3d start = ray.getFirst().add(blockCorner);
			final org.joml.Vector3d end = ray.getSecond().add(blockCorner);
			final RayTraceContext context = new RayTraceContext(
					start,
					end,
					RayTraceContext.Block.OUTLINE,
					RayTraceContext.Fluid.ANY,
					CollisionContext.empty()
			);
			final BlockRayTraceResult clip = this.level.clip(context);
			NozzleHoveringHelper.spawnWindHitParticle(
					this.level, helper.getContaining(this), clip,
					JOMLConversion.toJOML(start), this.range / 40
			);
		}
	}

	@Override
	public void sable$physicsTick(final ServerSubLevel subLevel, final RigidBodyHandle handle, final double timeStep) {
		final org.joml.Vector3d force = NozzleHoveringHelper.gatherForceFromRays(subLevel, timeStep, this.getLevel(), this.getBlockPos(), (NozzleBlockEntity) (Object) this, this.sable$rayPoints);

		if (force != null) {
			final QueuedForceGroup forceGroup = subLevel.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get());
			forceGroup.applyAndRecordPointForce(JOMLConversion.toJOML(org.joml.Vector3d.atCenterOf(this.getBlockPos())), force);
		}
	}
}