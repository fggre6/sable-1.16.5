package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.render_fixes;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.util.SublevelRenderOffsetHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.createmod.catnip.ghostblock.GhostBlockRenderer$TransparentGhostBlockRenderer")
public abstract class GhostBlockValueBoxMixin {

    // Additional pose stack has already been pushed by here
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V", ordinal = 0))
    public void sable$translate(final PoseStack ms, final double pX, final double pY, final double pZ) {
        final Vector3d camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();

        final Vector3d center = new Vector3d(pX + camera.x, pY + camera.y, pZ + camera.z);
        SublevelRenderOffsetHelper.posePlotToProjected(Sable.HELPER.getContainingClient(center), ms);

        final Vector3d translation = SublevelRenderOffsetHelper.translation(center);

        ms.translate(pX - translation.x, pY - translation.y, pZ - translation.z);
    }
}