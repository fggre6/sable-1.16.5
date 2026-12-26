package dev.ryanhcode.sable.mixin.player_freezing;

import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.mixinterface.respawn_point.ServerPlayerRespawnExtension;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFreezePlayerPacket;
import foundry.veil.api.network.VeilPacketManager;
import net.minecraft.network.NetworkManager;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.management.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(PlayerList.class)
public class PlayerListMixin {

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void sable$player(final NetworkManager connection, final ServerPlayerEntity serverPlayer, final CallbackInfo ci) {
        if (serverPlayer instanceof PlayerFreezeExtension) {
            final PlayerFreezeExtension extension = (PlayerFreezeExtension) serverPlayer;
            final UUID uuid = extension.sable$getFrozenToSubLevel();

            if (uuid != null) {
                VeilPacketManager.player(serverPlayer).sendPacket(new ClientboundFreezePlayerPacket(uuid, extension.sable$getFrozenToSubLevelAnchor()));
            }
        }
    }

    @Inject(method = "respawn", at = @At("TAIL"))
    private void sable$respawn(final ServerPlayerEntity oldPlayer, final boolean bl, final CallbackInfoReturnable<ServerPlayerEntity> cir) {
        final ServerPlayerEntity newPlayer = cir.getReturnValue();
        ((ServerPlayerRespawnExtension) newPlayer).sable$takeQueuedFreezeFrom(oldPlayer);
    }
}
