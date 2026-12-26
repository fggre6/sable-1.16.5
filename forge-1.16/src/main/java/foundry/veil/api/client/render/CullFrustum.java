package foundry.veil.api.client.render;

import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.util.math.AxisAlignedBB;

/**
 * Veil shim - Cull frustum wrapping vanilla ClippingHelper for 1.16.5.
 */
public class CullFrustum {

    private final ClippingHelper vanillaFrustum;

    public CullFrustum(ClippingHelper frustum) {
        this.vanillaFrustum = frustum;
    }

    public ClippingHelper getVanillaFrustum() {
        return vanillaFrustum;
    }

    public boolean testSphere(org.joml.Vector3d pos, float radius) {
        // Use vanilla frustum intersection test
        return vanillaFrustum.isVisible(
                new AxisAlignedBB(
                        pos.x - radius, pos.y - radius, pos.z - radius,
                        pos.x + radius, pos.y + radius, pos.z + radius));
    }

    public org.joml.Vector3d getPosition() {
        // 1.16.5: ClippingHelper uses camX/camY/camZ fields (not x/y/z)
        return new org.joml.Vector3d(vanillaFrustum.camX, vanillaFrustum.camY, vanillaFrustum.camZ);
    }
}