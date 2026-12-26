package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.frogports;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorInteractionHandler;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorShape;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChainConveyorInteractionHandler.class)
public class ChainConveyorInteractionHandlerMixin {

    @Shadow
    public static BlockPos selectedLift;

    @Shadow
    public static ChainConveyorShape selectedShape;

    @Redirect(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceToSqr(Lnet/minecraft/world/phys/Vector3d;)D"))
    private static double sable$addParticleInternal(final Vector3d instance, final Vector3d vec3) {
        return Sable.HELPER.distanceSquaredWithSubLevels(Minecraft.getInstance().level, instance, vec3);
    }

    @Redirect(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;subtract(Lnet/minecraft/world/phys/Vector3d;)Lnet/minecraft/world/phys/Vector3d;", ordinal = 0))
    private static Vector3d sable$fromSubLiftVec(final Vector3d from, final Vector3d liftVec, @Local(ordinal = 0) final ChainConveyorShape shape) {
        final SubLevel subLevel = Sable.HELPER.getContainingClient(liftVec);

        if (subLevel != null) {
            return subLevel.logicalPose().transformPositionInverse(from).subtract(liftVec);
        }

        return from.subtract(liftVec);
    }

    @Redirect(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;subtract(Lnet/minecraft/world/phys/Vector3d;)Lnet/minecraft/world/phys/Vector3d;", ordinal = 1))
    private static Vector3d sable$toSubLiftVec(final Vector3d to, final Vector3d liftVec, @Local(ordinal = 0) final ChainConveyorShape shape) {
        final SubLevel subLevel = Sable.HELPER.getContainingClient(liftVec);

        if (subLevel != null) {
            return subLevel.logicalPose().transformPositionInverse(to).subtract(liftVec);
        }

        return to.subtract(liftVec);
    }

    /**
     * @author RyanH
     * @reason Take sub-levels into account
     */
    @Overwrite
    public static void drawCustomBlockSelection(final PoseStack ms, final MultiBufferSource buffer, final Vector3d camera) {
        if (selectedLift == null || selectedShape == null)
            return;

        final VertexConsumer vb = buffer.getBuffer(RenderType.lines());

        ms.pushPose();

        Vector3d pos = Vector3d.atLowerCornerOf(selectedLift);

        final SubLevel subLevel = Sable.HELPER.getContainingClient(pos);

        if (subLevel instanceof ClientSubLevel) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
            final Pose3dc renderPose = clientSubLevel.renderPose();
            pos = renderPose.transformPosition(pos);
            ms.translate(pos.x() - camera.x, pos.y() - camera.y, pos.z() - camera.z);
            ms.mulPose(new Quaternionf(renderPose.orientation()));
        } else {
            ms.translate(pos.x() - camera.x, pos.y() - camera.y, pos.z() - camera.z);
        }

        ((ChainConveyorShapeAccessor) selectedShape).invokeDrawOutline(selectedLift, ms, vb);
        ms.popPose();
    }

}