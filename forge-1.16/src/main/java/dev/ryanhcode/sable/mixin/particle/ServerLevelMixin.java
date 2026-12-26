package dev.ryanhcode.sable.mixin.particle;

import dev.ryanhcode.sable.Sable;
import net.minecraft.dispenser.IPosition;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes the particle distance check take into account sub-levels
 */
@Mixin(ServerWorld.class)
public class ServerLevelMixin {

    @Redirect(method = "sendParticles(Lnet/minecraft/entity/player/ServerPlayerEntity;ZDDDLnet/minecraft/network/IPacket;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/BlockPos;closerThan(Lnet/minecraft/dispenser/IPosition;D)Z"))
    private boolean sable$sendParticlesCloserThan(final BlockPos blockPos, final IPosition pos, final double distance) {
        return Sable.HELPER.distanceSquaredWithSubLevels((ServerWorld) (Object) this,
                new Vector3d(pos.x(), pos.y(), pos.z()),
                blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5) < distance * distance;
    }
}
