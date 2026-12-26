package foundry.veil.api.client.render;

import net.minecraft.util.math.vector.Matrix4f;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import net.minecraft.util.math.vector.Quaternion;
import org.joml.Vector3d;

/**
 * Veil shim - World perspective renderer for 1.16.5.
 */
public class VeilLevelPerspectiveRenderer {

    public static boolean isRenderingPerspective() {
        return false;
    }

    public static void render(AdvancedFbo fbo, Matrix4f modelView, Matrix4f projection,
                              Vector3d position, Quaternion orientation, float scale,
                              float partialTick, boolean p7) {
        // No-op: perspective rendering not available on 1.16.5
    }
}