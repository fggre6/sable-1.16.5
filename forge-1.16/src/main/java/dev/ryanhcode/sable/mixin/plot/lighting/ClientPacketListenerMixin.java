package dev.ryanhcode.sable.mixin.plot.lighting;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.client.network.play.ClientPlayNetHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.play.server.SUpdateLightPacket;
import net.minecraft.world.lighting.WorldLightManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16.5 counterpart of the 1.21 ClientPacketListenerMixin.
 *
 * In 1.21, chunk light data is applied via ClientLevel.queueLightUpdate(Runnable) inside
 * handleLevelChunkWithLight, so plot chunks run that queued task immediately.
 * In 1.16.5, chunk data (SChunkDataPacket) and light data (SUpdateLightPacket) are separate
 * packets: handleLightUpdatePacked pushes nibble arrays into the client WorldLightManager via
 * queueSectionData, which is normally drained by WorldRenderer every frame through
 * runUpdates(Integer.MAX_VALUE, true, true). For chunks inside a plot, drain the queued
 * light updates immediately instead.
 */
@Mixin(ClientPlayNetHandler.class)
public abstract class ClientPacketListenerMixin {

    @Shadow @Final
    private ClientWorld level;

    @Inject(method = "handleLightUpdatePacked", at = @At("RETURN"))
    private void sable$flushPlotLightUpdates(final SUpdateLightPacket packet, final CallbackInfo ci) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);

        if (container != null && container.inBounds(packet.getX(), packet.getZ())) {
            final WorldLightManager lightEngine = this.level.getChunkSource().getLightEngine();
            lightEngine.runUpdates(Integer.MAX_VALUE, true, true);
        }
    }

}
