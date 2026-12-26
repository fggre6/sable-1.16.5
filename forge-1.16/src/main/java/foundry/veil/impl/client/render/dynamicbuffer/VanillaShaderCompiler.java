package foundry.veil.impl.client.render.dynamicbuffer;

import net.minecraft.client.shader.ShaderInstance;

import java.util.Collection;

/**
 * Veil shim - Vanilla shader compiler for 1.16.5.
 */
public class VanillaShaderCompiler {

    public static final VanillaShaderCompiler INSTANCE = new VanillaShaderCompiler();

    public static String getActiveDynamicBuffers(ShaderInstance shader) {
        return "";
    }

    public void reload(Collection<ShaderInstance> shaders) {
        // No-op
    }
}