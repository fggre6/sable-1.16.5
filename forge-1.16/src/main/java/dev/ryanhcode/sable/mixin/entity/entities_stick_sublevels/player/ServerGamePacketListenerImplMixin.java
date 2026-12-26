package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.player;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.player.ServerboundMovePlayerPacketExtension;
import net.minecraft.network.play.client.CPlayerPacket;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.play.ServerPlayNetHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetHandler.class)
public class ServerGamePacketListenerImplMixin {

    @Shadow(aliases = {"field_147369_b"})
    public ServerPlayerEntity player;

    @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketThreadUtil;ensureRunningOnSameThread(Lnet/minecraft/network/IPacket;Lnet/minecraft/network/INetHandler;Lnet/minecraft/world/server/ServerWorld;)V", shift = At.Shift.AFTER))
    public void handleMovePlayer(final CPlayerPacket packet, final CallbackInfo ci) {
        ((ServerboundMovePlayerPacketExtension) packet).sable$handle(this.player);
    }

    /**
     * FIXME: Don't just disable this check to handle sub-level freezing
     */
    @WrapOperation(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/ServerPlayerEntity;isChangingDimension()Z"))
    private boolean sable$disableMovedTooQuicklyCheck(final ServerPlayerEntity instance, final Operation<Boolean> original) {
        if (Sable.HELPER.getTrackingSubLevel(instance) != null) {
            return true;
        }

        return original.call(instance);
    }

}