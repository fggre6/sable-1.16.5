package dev.ryanhcode.sable.neoforge.mixin.compatibility.pmweather;

import dev.protomanly.pmweather.block.entity.AnemometerBlockEntity;
import dev.protomanly.pmweather.weather.WindEngine;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AnemometerBlockEntity.class)
public class AnemometerBlockEntityMixin {

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Ldev/protomanly/pmweather/weather/WindEngine;getWind(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/World;)Lnet/minecraft/world/phys/Vector3d;"))
    private Vector3d sable$redirectGetWind(final BlockPos position, final World level) {
        final Vector3d pos = Sable.HELPER.projectOutOfSubLevel(level, new Vector3d(position.getX(), position.getY() + 1, position.getZ()));
        return WindEngine.getWind(pos, level);
    }
}