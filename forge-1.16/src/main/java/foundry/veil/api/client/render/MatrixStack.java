package foundry.veil.api.client.render;

import net.minecraft.util.math.vector.Quaternion;

/**
 * Veil shim - Matrix stack wrapping Mojang's PoseStack for 1.16.5.
 */
public class MatrixStack {

    private final com.mojang.blaze3d.matrix.MatrixStack poseStack;

    public MatrixStack(com.mojang.blaze3d.matrix.MatrixStack poseStack) {
        this.poseStack = poseStack;
    }

    public com.mojang.blaze3d.matrix.MatrixStack getPoseStack() {
        return poseStack;
    }

    public void clear() {
        // Can't fully clear a Mojang MatrixStack; this is a best-effort
    }

    public void matrixPush() {
        poseStack.pushPose();
    }

    public void matrixPop() {
        poseStack.popPose();
    }

    public void rotateAround(Quaternion orientation, double x, double y, double z) {
        poseStack.translate(x, y, z);
        poseStack.mulPose(orientation);
        poseStack.translate(-x, -y, -z);
    }
}