package foundry.veil.api.network.handler;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/**
 * Veil shim - IPacket context providing access to level and player.
 */
public interface PacketContext {

    World level();

    PlayerEntity player();

    boolean isClientSide();
}