package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.contraptions;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.ContraptionHandlerClient;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes the right click interaction and contraption raytracing in Create to take into account sublevels
 */
@Mixin(ContraptionHandlerClient.class)
public abstract class ContraptionHandlerClientMixin {

    @Redirect(method = "getRayInputs", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceTo(Lnet/minecraft/world/phys/Vector3d;)D"))
    private static double sable$projectDistanceTo1(final Vector3d eyePos, final Vector3d itemPos) {
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(Minecraft.getInstance().level, eyePos, itemPos));
    }

    @Redirect(method = "rightClickingOnContraptionsGetsHandledLocally", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceTo(Lnet/minecraft/world/phys/Vector3d;)D"))
    private static double sable$projectDistanceTo2(final Vector3d eyePos, final Vector3d itemPos) {
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(Minecraft.getInstance().level, eyePos, itemPos));
    }

    @Redirect(method = "rightClickingOnContraptionsGetsHandledLocally",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/AbstractContraptionEntity;getBoundingBox()Lnet/minecraft/world/phys/AxisAlignedBB;"))
    private static AxisAlignedBB sable$moveBoundingBoxToProjectedPos(final AbstractContraptionEntity instance){
        final Vector3d projectedPos = Sable.HELPER.projectOutOfSubLevel(instance.level(), instance.getAnchorVec());
        final AxisAlignedBB boundingBox = instance.getBoundingBox();

        return boundingBox.move(Vector3d.ZERO.subtract(boundingBox.getCenter())).move(projectedPos);
    }

    @Redirect(method = "rayTraceContraption",
                at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/AbstractContraptionEntity;toLocalVector(Lnet/minecraft/world/phys/Vector3d;F)Lnet/minecraft/world/phys/Vector3d;"),
                remap = false)
    private static Vector3d sable$projectedContraptionClip(final AbstractContraptionEntity abce, Vector3d localVec, final float partialTicks){
        final ActiveSableCompanion helper = Sable.HELPER;
        final SubLevel sublevel1 = helper.getContaining(abce.level(), localVec);
        final SubLevel contraptionSublevel = helper.getContaining(abce);

        if (contraptionSublevel != sublevel1) {
            if (sublevel1 != null)
                localVec = sublevel1.logicalPose().transformPosition(localVec);

            if (contraptionSublevel != null)
                localVec = contraptionSublevel.logicalPose().transformPositionInverse(localVec);
        }

        return abce.toLocalVector(localVec, 1);
    }
}