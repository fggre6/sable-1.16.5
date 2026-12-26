package dev.ryanhcode.sable.mixin.water_occlusion;

import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(method = "render", at = @At("HEAD"))
    public void sable$updateWaterOcclusionManager(final float partialTicks, final long systemTime, final boolean renderWorld, final CallbackInfo ci) {
        WaterOcclusionRenderer.INSTANCE.update();
    }
}