package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.airflow;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FanProcessingType.class)
public interface FanProcessingTypeMixin {
	@WrapMethod(method = "getAt")
	private static FanProcessingType getAt(World level, BlockPos pos, Operation<FanProcessingType> original) {
		ActiveSableCompanion helper = Sable.HELPER;
		return helper.runIncludingSubLevels(level, pos.getCenter(), true, helper.getContaining(level, pos),
				(subLevel, relativePos) -> original.call(level, relativePos));
	}
}