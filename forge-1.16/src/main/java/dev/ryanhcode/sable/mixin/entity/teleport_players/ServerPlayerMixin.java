package dev.ryanhcode.sable.mixin.entity.teleport_players;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.Sable;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerMixin {

    @WrapMethod(method = "teleportTo(DDD)V")
    public void sable$teleportTo(final double x, final double y, final double z, final Operation<Void> original) {
        // In 1.16.5, ServerPlayerEntity has no getLevel() method; access the level field
        // (made public by access transformer) and cast to ServerWorld.
        final ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        final ServerWorld level = (ServerWorld) self.level;
        final Vector3d globalPos = Sable.HELPER.projectOutOfSubLevel(level, new Vector3d(x, y, z));
        original.call(globalPos.x, globalPos.y, globalPos.z);
    }

    // 1.16.5: teleportTo(ServerWorld, D, D, D, F, F)V - 6 params, void return (no Set<Flags> param)
    @WrapMethod(method = "teleportTo(Lnet/minecraft/world/server/ServerWorld;DDDFF)V")
    public void sable$teleportToCrossDimension(final ServerWorld serverLevel, final double x, final double y, final double z, final float yaw, final float pitch, final Operation<Void> original) {
        final Vector3d globalPos = Sable.HELPER.projectOutOfSubLevel(serverLevel, new Vector3d(x, y, z));
        original.call(serverLevel, globalPos.x, globalPos.y, globalPos.z, yaw, pitch);
    }
}
