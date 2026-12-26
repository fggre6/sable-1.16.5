package dev.ryanhcode.sable.mixin.plot;

import dev.ryanhcode.sable.SableClient;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {

    // Use @Shadow(remap = false) with SRG names because the refmap does not
    // generate entries for these fields, causing "not located" errors at runtime.
    @Shadow(remap = false) @Nullable public ClientWorld field_71441_e; // level

    @Shadow(remap = false) private volatile boolean field_71445_n; // pause

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/tutorial/Tutorial;onLookAt(Lnet/minecraft/client/world/ClientWorld;Lnet/minecraft/util/math/RayTraceResult;)V"))
    private void sable$tickPlotContainer(final CallbackInfo ci) {
        if (this.field_71441_e != null) {
            SableClient.NETWORK_EVENT_LOOP.runAllTasks();

            if (!this.field_71445_n) {
                ((SubLevelContainerHolder) this.field_71441_e).sable$getPlotContainer().tick();
            }
        } else {
            SableClient.NETWORK_EVENT_LOOP.clear();
        }
    }
}