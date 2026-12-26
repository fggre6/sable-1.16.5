package dev.ryanhcode.sable.mixin.entity.entity_rendering;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import foundry.veil.api.client.render.MatrixStack;
import foundry.veil.api.client.render.VeilRenderBridge;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class LevelRendererMixin {

    @Inject(method = "renderEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getYRot()F"))
    private void renderEntityOnSubLevel(final Entity entity,
                                        final double cameraX,
                                        final double cameraY,
                                        final double cameraZ,
                                        final float partialTick,
                                        final com.mojang.blaze3d.matrix.MatrixStack poseStack,
                                        final IRenderTypeBuffer multiBufferSource,
                                        final CallbackInfo ci,
                                        @Local(ordinal = 3) final LocalDoubleRef entityX,
                                        @Local(ordinal = 4) final LocalDoubleRef entityY,
                                        @Local(ordinal = 5) final LocalDoubleRef entityZ,
                                        @Share("renderPose") final LocalRef<Pose3dc> renderPoseShare) {
        // Render the entity on the data
        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(entity);

        if (subLevel == null) {
            // Tracking sub-levels
            final SubLevel trackingSubLevel = Sable.HELPER.getTrackingSubLevel(entity);

            if (trackingSubLevel instanceof ClientSubLevel && !entity.isPassenger()) {
                ClientSubLevel clientSubLevel = (ClientSubLevel) trackingSubLevel;
                final Vector3d oldTrackingPosLocal = trackingSubLevel.lastPose().transformPositionInverse(new Vector3d(entity.xOld, entity.yOld, entity.zOld));
                final Vector3d newTrackingPosLocal = trackingSubLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(entity.position()));

                final Vector3d interpolatedTrackingPosLocal = new Vector3d(
                        MathHelper.lerp(partialTick, oldTrackingPosLocal.x, newTrackingPosLocal.x),
                        MathHelper.lerp(partialTick, oldTrackingPosLocal.y, newTrackingPosLocal.y),
                        MathHelper.lerp(partialTick, oldTrackingPosLocal.z, newTrackingPosLocal.z)
                );

                final Pose3dc renderPose = clientSubLevel.renderPose(partialTick);
                renderPose.transformPosition(interpolatedTrackingPosLocal);

                entityX.set(interpolatedTrackingPosLocal.x);
                entityY.set(interpolatedTrackingPosLocal.y);
                entityZ.set(interpolatedTrackingPosLocal.z);
            }

            return;
        }

        final Pose3dc renderPose = subLevel.renderPose(partialTick);
        final Vector3d transformedPosition = renderPose.transformPosition(new Vector3d(entityX.get(), entityY.get(), entityZ.get()));

        renderPoseShare.set(renderPose);

        entityX.set(transformedPosition.x);
        entityY.set(transformedPosition.y);
        entityZ.set(transformedPosition.z);
    }

    @WrapOperation(method = "renderEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRendererManager;render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V"))
    private void renderEntity(final EntityRendererManager instance,
                              final Entity entity,
                              final double x,
                              final double y,
                              final double z,
                              final float g,
                              final float h,
                              final com.mojang.blaze3d.matrix.MatrixStack poseStack,
                              final IRenderTypeBuffer multiBufferSource,
                              final int i,
                              final Operation<Void> original,
                              @Share("renderPose") final LocalRef<Pose3dc> renderPoseShare) {
        final Pose3dc pose = renderPoseShare.get();
        if (pose != null) {
            final MatrixStack matrixStack = VeilRenderBridge.create(poseStack);
            matrixStack.matrixPush();
            matrixStack.rotateAround(pose.orientation(), x, y, z);
            original.call(instance, entity, x, y, z, g, h, poseStack, multiBufferSource, i);
            matrixStack.matrixPop();
        } else {
            original.call(instance, entity, x, y, z, g, h, poseStack, multiBufferSource, i);
        }
    }
}