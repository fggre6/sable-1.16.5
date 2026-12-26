package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.frogports;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.logistics.packagePort.PackagePortPlacementPacket;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.math.vector.Vector3d;import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes the distance check done by Create's {@link PackagePortPlacementPacket} handling take sub-levels into account.
 */
@Mixin(PackagePortPlacementPacket.class)
public class PackagePortPlacementPacketMixin {

    @Redirect(method = "handle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;closerThan(Lnet/minecraft/core/Vector3d;D)Z"))
    private boolean sable$handle(final Vector3d instance, final Vector3d position, final double d, @Local(argsOnly = true) final ServerPlayer player) {
        return Sable.HELPER.distanceSquaredWithSubLevels(player.level(), instance, position.x(), position.y(), position.z()) < d * d;
    }

}