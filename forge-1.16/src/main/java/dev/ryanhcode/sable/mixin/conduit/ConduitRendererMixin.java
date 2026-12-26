package dev.ryanhcode.sable.mixin.conduit;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.tileentity.ConduitTileEntityRenderer;
import net.minecraft.tileentity.ConduitTileEntity;
import net.minecraft.util.math.vector.Quaternion;
import org.joml.Quaterniondc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConduitTileEntityRenderer.class)
public class ConduitRendererMixin {
    @Inject(method = "render(Lnet/minecraft/tileentity/ConduitTileEntity;FLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;II)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/matrix/MatrixStack;mulPose(Lnet/minecraft/util/math/vector/Quaternion;)V", ordinal = 5))
    private void sable$reorientEye(final ConduitTileEntity blockEntity, final float partialTick, final MatrixStack poseStack, final IRenderTypeBuffer bufferSource, final int packedLight, final int packedOverlay, final CallbackInfo ci) {
        final SubLevelAccess subLevel = Sable.HELPER.getContaining(blockEntity);
        if (subLevel instanceof ClientSubLevel) {
            final Quaterniondc orientation = ((ClientSubLevel) subLevel).renderPose(partialTick).orientation();
            final Quaternion quat = new Quaternion((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w());
            quat.conj();
            poseStack.mulPose(quat);
        }
    }
}
