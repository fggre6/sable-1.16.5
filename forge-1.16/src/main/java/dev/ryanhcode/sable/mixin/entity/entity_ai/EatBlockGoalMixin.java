package dev.ryanhcode.sable.mixin.entity.entity_ai;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.goal.EatGrassGoal;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EatGrassGoal.class)
public class EatBlockGoalMixin {

	@WrapOperation(method = {"tick", "canUse"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/MobEntity;blockPosition()Lnet/minecraft/util/math/BlockPos;"))
	private BlockPos sable$blockPosition(MobEntity instance, Operation<BlockPos> original) {
		BlockPos pos = original.call(instance);
		SubLevelAccess subLevel = Sable.HELPER.getTrackingSubLevel(instance);
		if(subLevel != null) {
			org.joml.Vector3d transformed = subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(instance.position()));
			pos = new BlockPos(transformed.x, transformed.y, transformed.z);
		}

		return pos;
	}

}