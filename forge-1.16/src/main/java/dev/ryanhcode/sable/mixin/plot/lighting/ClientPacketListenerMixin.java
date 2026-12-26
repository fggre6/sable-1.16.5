package dev.ryanhcode.sable.mixin.plot.lighting;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.network.play.ClientPlayNetHandler;
import net.minecraft.network.play.server.SChunkDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPlayNetHandler.class)
public class ClientPacketListenerMixin {

    @WrapOperation(method = "handleLevelChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientWorld;queueLightUpdate(Ljava/lang/Runnable;)V"))
    private void sable$queueLightData(final ClientWorld instance, final Runnable task, final Operation<Void> original, @Local(argsOnly = true) final SChunkDataPacket packet) {
        final ClientSubLevelContainer container = SubLevelContainer.getContainer(instance);

        if (container.inBounds(packet.getX(), packet.getZ())) {
            task.run();
            instance.getLightEngine().runLightUpdates();
            return;
        }

        original.call(instance, task);
    }

}