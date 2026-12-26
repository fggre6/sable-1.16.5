package dev.ryanhcode.sable.mixin.entity.entity_rendering;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import foundry.veil.api.client.render.VeilRenderBridge;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Quaternion;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Renders entities on sub-levels with their sub-level pose applied.
 * <p>
 * 1.16.5 has no {@code Entity.getYRot()} invocation in {@code WorldRenderer.renderEntity}
 * (it reads the {@code Entity.yRot} field directly), so all position/rotation adjustments are
 * performed inside a single {@link WrapOperation} on {@code EntityRendererManager.render}.
 * Coordinates passed to {@code EntityRendererManager.render} are camera-relative, so the
 * sub-level pose is applied in world space as a delta and re-applied to those coordinates.
 */
@Mixin(WorldRenderer.class)
public class LevelRendererMixin {

    @WrapOperation(method = "renderEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRendererManager;render(Lnet/minecraft/entity/Entity;DDDFFLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;I)V"))
    private void renderEntity(final EntityRendererManager instance,
                              final Entity entity,
                              final double x,
                              final double y,
                              final double z,
                              final float yaw,
                              final float partialTick,
                              final MatrixStack poseStack,
                              final IRenderTypeBuffer multiBufferSource,
                              final int packedLight,
                              final Operation<Void> original) {
        final Vector3d interpolatedWorld = new Vector3d(
                MathHelper.lerp(partialTick, entity.xOld, entity.getX()),
                MathHelper.lerp(partialTick, entity.yOld, entity.getY()),
                MathHelper.lerp(partialTick, entity.zOld, entity.getZ())
        );

        // Render the entity on the data
        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(entity);

        if (subLevel != null) {
            final Pose3dc renderPose = subLevel.renderPose(partialTick);
            final Vector3d transformedPosition = renderPose.transformPosition(interpolatedWorld, new Vector3d());
            final double renderX = x + (transformedPosition.x - interpolatedWorld.x);
            final double renderY = y + (transformedPosition.y - interpolatedWorld.y);
            final double renderZ = z + (transformedPosition.z - interpolatedWorld.z);

            final Quaterniondc orientation = renderPose.orientation();
            final foundry.veil.api.client.render.MatrixStack matrixStack = VeilRenderBridge.create(poseStack);
            matrixStack.matrixPush();
            matrixStack.rotateAround(
                    new Quaternion((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w()),
                    renderX, renderY, renderZ);
            original.call(instance, entity, renderX, renderY, renderZ, yaw, partialTick, poseStack, multiBufferSource, packedLight);
            matrixStack.matrixPop();
            return;
        }

        // Tracking sub-levels
        final SubLevel trackingSubLevel = (SubLevel) Sable.HELPER.getTrackingSubLevel(entity);

        if (trackingSubLevel instanceof ClientSubLevel && !entity.isPassenger()) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) trackingSubLevel;
            final Vector3d oldTrackingPosLocal = trackingSubLevel.lastPose().transformPositionInverse(
                    new Vector3d(entity.xOld, entity.yOld, entity.zOld), new Vector3d());
            final Vector3d newTrackingPosLocal = trackingSubLevel.logicalPose().transformPositionInverse(
                    JOMLConversion.toJOML(entity.position()), new Vector3d());

            final Vector3d interpolatedTrackingPosLocal = new Vector3d(
                    MathHelper.lerp(partialTick, oldTrackingPosLocal.x, newTrackingPosLocal.x),
                    MathHelper.lerp(partialTick, oldTrackingPosLocal.y, newTrackingPosLocal.y),
                    MathHelper.lerp(partialTick, oldTrackingPosLocal.z, newTrackingPosLocal.z)
            );

            final Pose3dc renderPose = clientSubLevel.renderPose(partialTick);
            final Vector3d desiredWorld = renderPose.transformPosition(interpolatedTrackingPosLocal, new Vector3d());

            original.call(instance, entity,
                    x + (desiredWorld.x - interpolatedWorld.x),
                    y + (desiredWorld.y - interpolatedWorld.y),
                    z + (desiredWorld.z - interpolatedWorld.z),
                    yaw, partialTick, poseStack, multiBufferSource, packedLight);
            return;
        }

        original.call(instance, entity, x, y, z, yaw, partialTick, poseStack, multiBufferSource, packedLight);
    }
}
