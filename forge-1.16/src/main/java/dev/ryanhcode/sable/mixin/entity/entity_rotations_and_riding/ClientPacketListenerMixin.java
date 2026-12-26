package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.play.ClientPlayNetHandler;
import net.minecraft.network.play.server.SPlayerPositionLookPacket;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetHandler.class)
public class ClientPacketListenerMixin {

    @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/NetworkManager;send(Lnet/minecraft/network/IPacket;)V", ordinal = 0, shift = At.Shift.BEFORE))
    private void sable$onHandleMovePlayer(final SPlayerPositionLookPacket clientboundPlayerPositionPacket, final CallbackInfo ci) {
        final PlayerEntity player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        final SubLevelAccess subLevel = Sable.HELPER.getContaining(player);
        if (subLevel != null) {
            final net.minecraft.util.math.vector.Vector3d projected = JOMLConversion.toMojang(
                    subLevel.logicalPose().transformPosition(JOMLConversion.toJOML(player.position())));
            player.setPos(projected);
            player.xOld = player.getX();
            player.yOld = player.getY();
            player.zOld = player.getZ();
        }
    }

}