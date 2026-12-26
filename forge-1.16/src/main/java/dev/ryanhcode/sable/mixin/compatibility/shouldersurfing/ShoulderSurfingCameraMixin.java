package dev.ryanhcode.sable.mixin.compatibility.shouldersurfing;

import com.github.exopandora.shouldersurfing.client.ShoulderSurfingCamera;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ShoulderSurfingCamera.class)
public class ShoulderSurfingCameraMixin {

    @Redirect(method = "maxZoom", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceTo(Lnet/minecraft/world/phys/Vector3d;)D"))
    private static double distanceTo(final Vector3d instance, final Vector3d vec, @Local(argsOnly = true) final IBlockReader level) {
        return level instanceof World ? Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels((World) level, instance, vec)) : instance.distanceTo(vec);
    }
}