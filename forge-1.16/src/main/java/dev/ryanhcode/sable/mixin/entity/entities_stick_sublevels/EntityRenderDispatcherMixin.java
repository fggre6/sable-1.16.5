package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.EntityStickExtension;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.LivingEntityStickExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRendererManager.class)
public class EntityRenderDispatcherMixin {

    @Inject(method = "renderHitbox", at = @At("TAIL"))
    private void renderHitbox(final MatrixStack poseStack, final IVertexBuilder vertexConsumer, final Entity entity, final float partialTicks, final CallbackInfo ci) {
        // collision hitbox
        final SubLevel tracking = (SubLevel) Sable.HELPER.getTrackingSubLevel(entity);

        if (tracking instanceof ClientSubLevel) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) tracking;
            Quaterniondc customOrientation = EntitySubLevelUtil.getCustomEntityOrientation(entity, partialTicks);
            if (customOrientation == null)
                customOrientation = JOMLConversion.QUAT_IDENTITY;

            final double yaw = SubLevelEntityCollision.getHitBoxYaw(clientSubLevel.renderPose());

            poseStack.pushPose();
            final AxisAlignedBB bounds = entity.getBoundingBox().move(-entity.getX(), -entity.getY(), -entity.getZ());
            poseStack.translate(0.0, entity.getEyeHeight(), 0.0);
            final org.joml.Quaternionf jomlQuat = new Quaternionf(customOrientation).rotateY((float) yaw);
            poseStack.mulPose(new net.minecraft.util.math.vector.Quaternion(jomlQuat.x(), jomlQuat.y(), jomlQuat.z(), jomlQuat.w()));
            poseStack.translate(0.0, -entity.getEyeHeight(), 0.0);
            WorldRenderer.renderLineBox(poseStack, vertexConsumer, bounds, 1.0F, 1.0F, 0.0F, 0.4F);
            poseStack.popPose();
        }

        if (entity instanceof EntityStickExtension) {
            final EntityStickExtension duck = (EntityStickExtension) entity;
            final org.joml.Vector3d plotPosition = duck.sable$getPlotPosition();
            if (plotPosition != null) {
                final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContaining(entity.level, JOMLConversion.toMojang(plotPosition));
                if (subLevel != null) {
                    final Vector3d cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
                    final org.joml.Vector3d projectedPos = subLevel.renderPose().transformPosition(plotPosition);

                    poseStack.popPose();
                    final AxisAlignedBB aABB = entity.getBoundingBox().move(projectedPos.x - cam.x - entity.getX(), projectedPos.y - cam.y - entity.getY(), projectedPos.z - cam.z - entity.getZ());
                    WorldRenderer.renderLineBox(poseStack, vertexConsumer, aABB, 0.0F, 1.0F, 0.0F, 0.2F);

                    if (entity instanceof LivingEntityStickExtension) {
                        final LivingEntityStickExtension livingDuck = (LivingEntityStickExtension) entity;
                        final org.joml.Vector3d serverProjectedPos = subLevel.renderPose().transformPosition(livingDuck.sable$getLerpTarget());
                        final AxisAlignedBB aABB3 = entity.getBoundingBox().move(serverProjectedPos.x - cam.x - entity.getX(), serverProjectedPos.y - cam.y - entity.getY(), serverProjectedPos.z - cam.z - entity.getZ());
                        WorldRenderer.renderLineBox(poseStack, vertexConsumer, aABB3, 1.0F, 0.0F, 1.0F, 0.2F);
                    }

                    poseStack.pushPose();
                }
            }
        }
    }
}