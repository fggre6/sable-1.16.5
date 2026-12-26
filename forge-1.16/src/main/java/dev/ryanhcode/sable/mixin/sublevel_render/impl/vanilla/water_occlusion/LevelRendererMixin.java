package dev.ryanhcode.sable.mixin.sublevel_render.impl.vanilla.water_occlusion;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import dev.ryanhcode.sable.sublevel.render.SableShaderStorage;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.shader.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16.5 adaptation of the water occlusion render hooks.
 * WorldRenderer.renderChunkLayer replaces the 1.20+ renderSectionLayer, and
 * RenderType.setupRenderState() replaces ShaderInstance.apply().
 */
@Mixin(WorldRenderer.class)
public class LevelRendererMixin {

    @Inject(method = "renderChunkLayer", at = @At("HEAD"))
    private void sable$preRenderSectionLayers(final RenderType renderType, final MatrixStack matrixStack,
                                              final double x, final double y, final double z, final CallbackInfo ci) {
        if (renderType == RenderType.translucent()) {
            WaterOcclusionRenderer.INSTANCE.preRenderTranslucent(matrixStack.last().pose(), null);
        }
    }

    // Sodium's @Overwrite of renderChunkLayer removes RenderType.setupRenderState(),
    // so anchor to TAIL (always present) and make optional to stay compatible.
    @Inject(method = "renderChunkLayer", at = @At("TAIL"), require = 0)
    private void sable$onRenderSectionLayer(final RenderType renderType, final MatrixStack matrixStack,
                                            final double x, final double y, final double z, final CallbackInfo ci) {
        if (renderType == RenderType.translucent()) {
            // 1.16.5: translucent chunks use the fixed pipeline; SableShaderStorage is null here.
            final ShaderInstance shader = SableShaderStorage.getCurrent();
            if (shader != null) {
                WaterOcclusionRenderer.INSTANCE.setupTranslucentShader(shader);
            }
        }
    }
}
