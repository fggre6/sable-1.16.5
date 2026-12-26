package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.render_fixes;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRenderer;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.vector.Vector3d;import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChainConveyorRenderer.class)
public class ChainConveyorRendererMixin {

    @Redirect(method = "renderChains", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;closerThan(Lnet/minecraft/core/Vector3d;D)Z"))
    public boolean sable$fixMipDistance(final Vector3d instance, final Vector3d position, final double d) {
        return Sable.HELPER.distanceSquaredWithSubLevels(Minecraft.getInstance().level, instance, position.x(), position.y(), position.z()) < d * d;
    }
}