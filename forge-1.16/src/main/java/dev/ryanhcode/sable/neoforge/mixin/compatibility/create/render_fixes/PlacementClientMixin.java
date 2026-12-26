package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.render_fixes;


import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.createmod.catnip.placement.PlacementClient;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PlacementClient.class)
public class PlacementClientMixin {

    @Redirect(method = "drawDirectionIndicator",
            at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vector3i;)Lnet/minecraft/world/phys/Vector3d;"),
            remap = false)
    private static Vector3d sable$projectLastTargetedPos(final Vector3i pos) {
        return JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(Minecraft.getInstance().level, JOMLConversion.atCenterOf(pos)));
    }
}