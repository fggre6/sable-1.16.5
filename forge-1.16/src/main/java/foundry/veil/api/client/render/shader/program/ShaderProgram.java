package foundry.veil.api.client.render.shader.program;

import foundry.veil.api.client.render.shader.uniform.ShaderUniform;
import net.minecraft.util.math.vector.Matrix4f;

/**
 * Veil shim - Shader program for 1.16.5.
 * Minimal stub that allows compilation.
 */
public class ShaderProgram {

    public boolean isValid() {
        return false;
    }

    public void bind() {
        // No-op
    }

    public static void unbind() {
        // No-op
    }

    public void setDefaultUniforms(int mode, Matrix4f modelView, Matrix4f projection) {
        // No-op
    }

    public void bindSamplers(int startIndex) {
        // No-op
    }

    public ShaderUniform getUniform(String name) {
        return null;
    }

    public void free() {
        // No-op
    }
}