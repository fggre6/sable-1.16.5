package dev.ryanhcode.sable.mixin.particle;

import dev.ryanhcode.sable.Sable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes the particle distance check take into account sub-levels
 */
@Mixin(ServerWorld.class)
public class ServerLevelMixin {

    @Redirect(method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/IPacket;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerToCenterThan(Lnet/minecraft/core/Vector3d;D)Z"))
    private boolean sable$sendParticlesCloserToCenterThan(final BlockPos blockPos, final Vector3d pos, final double distance) {
        return Sable.HELPER.distanceSquaredWithSubLevels((ServerWorld) (Object) this, pos, blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) < distance * distance;
    }
}