package dev.ryanhcode.sable.mixin.compatibility.computercraft;

import com.llamalad7.mixinextras.sugar.Local;
import dan200.computercraft.api.network.PacketReceiver;
import dan200.computercraft.shared.peripheral.modem.wireless.WirelessNetwork;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WirelessNetwork.class)
public class WirelessNetworkMixin {

    @Redirect(remap = false, method = "tryTransmit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceToSqr(Lnet/minecraft/world/phys/Vector3d;)D"))
    private static double getPosition(final Vector3d a, final Vector3d b, @Local(ordinal = 0, argsOnly = true) final PacketReceiver packetReceiver) {
        return Sable.HELPER.distanceSquaredWithSubLevels(packetReceiver.getLevel(), a, b);
    }

}