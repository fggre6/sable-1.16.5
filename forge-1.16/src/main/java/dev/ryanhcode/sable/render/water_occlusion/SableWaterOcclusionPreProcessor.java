package dev.ryanhcode.sable.render.water_occlusion;

import foundry.veil.api.client.render.shader.processor.ShaderPreProcessor;

/**
 * 1.16.5: Veil's GLSL preprocessor / glslprocessor API is not available.
 * Kept as a no-op shim so the water occlusion constants remain resolvable
 * while the shader-based depth test is degraded safely.
 */
public class SableWaterOcclusionPreProcessor implements ShaderPreProcessor {
    public static final String CLOSE_SAMPLER_NAME = "SableCloseSampler";
    public static final String FAR_SAMPLER_NAME = "SableFarSampler";
    public static final String ENABLE_UNIFORM = "SableWaterOcclusionEnabled";
    public static final String SCREEN_SIZE_UNIFORM = "ScreenSize";

    @Override
    public void modify(final Context ctx, final Object tree) {
        // 1.16.5 has no GlslTree / GlslParser injection pipeline; no-op.
    }
}
