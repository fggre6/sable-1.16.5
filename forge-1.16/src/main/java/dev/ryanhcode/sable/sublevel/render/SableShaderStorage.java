package dev.ryanhcode.sable.sublevel.render;

import net.minecraft.client.shader.ShaderInstance;

/**
 * Tracks the currently active shader, since 1.16.5 lacks RenderSystem.getShader().
 * Populated by ShaderInstanceMixin when ShaderInstance.apply() is called.
 */
public final class SableShaderStorage {

    private static ShaderInstance currentShader;

    public static void setCurrentShader(ShaderInstance shader) {
        currentShader = shader;
    }

    public static ShaderInstance getCurrent() {
        return currentShader;
    }
}
