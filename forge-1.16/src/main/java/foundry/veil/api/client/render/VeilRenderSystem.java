package foundry.veil.api.client.render;

import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.client.render.shader.block.DynamicShaderBlock;
import foundry.veil.impl.client.render.dynamicbuffer.VanillaShaderCompiler;

import java.util.concurrent.Executor;

/**
 * Veil shim - Render system for 1.16.5.
 * Most methods are no-ops or return defaults since Veil doesn't exist.
 */
public class VeilRenderSystem {

    private static final Renderer RENDERER = new Renderer();
    private static CullFrustum cullingFrustum = null;

    public static boolean hasImGui() {
        return false; // ImGui not available on 1.16.5
    }

    public static boolean directStateAccessSupported() {
        return false;
    }

    public static void rebuildChunks() {
        // No-op
    }

    public static CullFrustum getCullingFrustum() {
        return cullingFrustum;
    }

    public static void setCullingFrustum(CullFrustum frustum) {
        cullingFrustum = frustum;
    }

    public static Executor renderThreadExecutor() {
        return Runnable::run;
    }

    public static <T> void bind(String name, DynamicShaderBlock<T> block) {
        // No-op: shader blocks not available
    }

    public static void unbind(DynamicShaderBlock<?> block) {
        // No-op
    }

    public static Renderer renderer() {
        return RENDERER;
    }

    /**
     * Minimal renderer stub.
     */
    public static class Renderer {
        public VanillaShaderCompiler getVanillaShaderCompiler() {
            return VanillaShaderCompiler.INSTANCE;
        }

        public FramebufferManager getFramebufferManager() {
            return new FramebufferManager();
        }

        public ShaderManager getShaderManager() {
            return new ShaderManager();
        }

        public ShaderDefinitions getShaderDefinitions() {
            return new ShaderDefinitions();
        }
    }

    public static class FramebufferManager {
        public AdvancedFbo getFramebuffer(net.minecraft.util.ResourceLocation id) {
            return null;
        }
    }

    public static class ShaderManager {
        public java.util.concurrent.CompletableFuture<foundry.veil.api.client.render.shader.program.ShaderProgram> createDynamicProgram(
                net.minecraft.util.ResourceLocation id,
                it.unimi.dsi.fastutil.ints.Int2ObjectMap<String> defines) {
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        }
    }

    public static class ShaderDefinitions {
        public void set(String key, String value) {
            // No-op
        }
    }
}