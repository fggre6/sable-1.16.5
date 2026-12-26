package dev.ryanhcode.sable.mixin.entity.entity_rotations_and_riding;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import org.joml.Quaterniond;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Rotates entity rendering to match the sub-level's rotation
 */
@Mixin(EntityRendererManager.class)
public class EntityRenderDispatcherMixin {

    @Shadow private World level;
    @Unique
    private boolean sable$rotated = false;

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/matrix/MatrixStack;translate(DDD)V", shift = At.Shift.AFTER, ordinal = 0))
    private <E extends Entity> void sable$rotateEntity(final E entity, final double d, final double e, final double f, final float g, final float h, final MatrixStack poseStack, final IRenderTypeBuffer multiBufferSource, final int i, final CallbackInfo ci) {
        if (!EntitySubLevelUtil.shouldKick(entity)) {
            return;
        }

        final Quaterniond orientation = EntitySubLevelRotationHelper.getEntityOrientation(entity, x -> ((ClientSubLevel) x).renderPose(), h, EntitySubLevelRotationHelper.Type.ENTITY);

        if (orientation == null) {
            return;
        }

        poseStack.pushPose();

        final Vector3d eyeOffset = entity.getEyePosition(h).subtract(entity.position());

        final Vector3d offset = JOMLConversion.toMojang(
                Sable.HELPER.getEyePositionInterpolated(entity, h).subtract(JOMLConversion.toJOML(entity.getEyePosition(h))));
        poseStack.translate(offset.x, offset.y, offset.z);

        poseStack.translate(eyeOffset.x, eyeOffset.y, eyeOffset.z);
        poseStack.mulPose(new Quaternion((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w()));
        poseStack.translate(-eyeOffset.x, -eyeOffset.y, -eyeOffset.z);

        this.sable$rotated = true;
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isInvisible()Z"))
    private void sable$popPose1(final Entity entity, final double d, final double e, final double f, final float g, final float h, final MatrixStack poseStack, final IRenderTypeBuffer multiBufferSource, final int i, final CallbackInfo ci) {
        if (this.sable$rotated) {
            poseStack.popPose();
            this.sable$rotated = false;
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/matrix/MatrixStack;popPose()V", shift = At.Shift.BEFORE))
    private void sable$popPose2(final Entity entity, final double d, final double e, final double f, final float g, final float h, final MatrixStack poseStack, final IRenderTypeBuffer multiBufferSource, final int i, final CallbackInfo ci) {
        if (this.sable$rotated) {
            poseStack.popPose();
            this.sable$rotated = false;
        }
    }
}
