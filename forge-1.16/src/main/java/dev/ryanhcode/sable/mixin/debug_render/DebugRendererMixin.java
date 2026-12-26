package dev.ryanhcode.sable.mixin.debug_render;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(DebugRenderer.class)
public class DebugRendererMixin {

    /**
     * @author RyanH
     * @reason Take into account sub-levels
     */
    @Overwrite
    public static void renderFilledBox(final MatrixStack poseStack, final IRenderTypeBuffer bufferSource, final BlockPos blockPos, final float f, final float g, final float h, final float i, final float j) {
        final ActiveRenderInfo camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (camera.isInitialized()) {
            final ClientSubLevel subLevel = Sable.HELPER.getContainingClient(blockPos);

            if (subLevel != null) {
                poseStack.pushPose();
                final Pose3dc renderPose = subLevel.renderPose();
                final Vector3d pos = renderPose.transformPosition(blockPos.getCenter()).subtract(camera.getPosition());
                poseStack.translate(pos.x, pos.y, pos.z);
                poseStack.mulPose(new Quaternionf(renderPose.orientation()));
                DebugRenderer.renderFilledBox(poseStack, bufferSource, new AxisAlignedBB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0).inflate(0.5).inflate(f), g, h, i, j);
                poseStack.popPose();
                return;
            }

            final Vector3d relativePos = camera.getPosition().reverse();
            final AxisAlignedBB box = new AxisAlignedBB(blockPos).move(relativePos).inflate(f);


            DebugRenderer.renderFilledBox(poseStack, bufferSource, box, g, h, i, j);
        }
    }

}