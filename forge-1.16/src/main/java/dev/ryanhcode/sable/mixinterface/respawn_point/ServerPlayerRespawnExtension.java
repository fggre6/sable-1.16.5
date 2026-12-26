package dev.ryanhcode.sable.mixinterface.respawn_point;

import net.minecraft.entity.player.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.AbstractMap;
import java.util.UUID;

public interface ServerPlayerRespawnExtension {
    @Nullable UUID sable$getRespawnPoint();

    void sable$setRespawnPoint(@Nullable UUID respawnPoint);

    void sable$takeQueuedFreezeFrom(ServerPlayerEntity oldPlayer);

    @Nullable AbstractMap.SimpleEntry<UUID, Vector3d> sable$getQueuedFreeze();

    void sable$setQueuedFreeze(@Nullable AbstractMap.SimpleEntry<UUID, Vector3d> queuedFreeze);
}
