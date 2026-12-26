package foundry.veil.api.client.render;

import net.minecraft.client.renderer.culling.ClippingHelper;
import com.mojang.blaze3d.matrix.MatrixStack;

/**
 * Veil shim - Bridge between vanilla types and Veil render types for 1.16.5.
 */
public class VeilRenderBridge {

    public static foundry.veil.api.client.render.MatrixStack create(com.mojang.blaze3d.matrix.MatrixStack poseStack) {
        return new foundry.veil.api.client.render.MatrixStack(poseStack);
    }

    public static CullFrustum create(ClippingHelper frustum) {
        return new CullFrustum(frustum);
    }
}