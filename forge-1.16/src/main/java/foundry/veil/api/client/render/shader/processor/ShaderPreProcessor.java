package foundry.veil.api.client.render.shader.processor;

import net.minecraft.util.ResourceLocation;

/**
 * Veil shim - Shader pre-processor interface for 1.16.5.
 * This is a minimal interface; actual GLSL processing is not available.
 */
public interface ShaderPreProcessor {

    void modify(Context ctx, Object tree) throws Exception;

    /**
     * Base context for shader preprocessing.
     */
    interface Context {
        boolean isVertex();
        boolean isFragment();
        boolean isSourceFile();
        void include(Object tree, ResourceLocation location, IncludeOverloadStrategy strategy);
    }

    /**
     * Veil-specific context.
     */
    interface VeilContext extends Context {
        boolean isDynamic();
        ResourceLocation name();
        void addDefinitionDependency(String definition);
    }

    /**
     * Minecraft-specific context.
     */
    interface MinecraftContext extends Context {
        String shaderInstance();
    }

    /**
     * Strategy for including other shader files.
     */
    enum IncludeOverloadStrategy {
        FAIL,
        SOURCE
    }
}