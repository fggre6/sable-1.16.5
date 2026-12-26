package dev.ryanhcode.sable.mixin.sublevel_sounds;

import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes sound distance checks take into account sublevels
 */
@Mixin(ClientWorld.class)
public class ClientLevelMixin {

    @Redirect(method = "playLocalSound(DDDLnet/minecraft/util/SoundEvent;Lnet/minecraft/util/SoundCategory;FFZ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/vector/Vector3d;distanceToSqr(DDD)D"))
    private double sable$playSound(final Vector3d instance, final double x, final double y, final double z) {
        return Sable.HELPER.distanceSquaredWithSubLevels(Minecraft.getInstance().level, instance, x, y, z);
    }

}