package dev.ryanhcode.sable.mixin.camera.camera_rotation;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.SableMinecraftTimerProvider;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_zoom.SableCameraPoseHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.IngameGui;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Quaternion;
import org.joml.Quaterniond;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Function;

/**
 * Fix f3 crosshair when riding entity in sub-level.
 *
 * <p>1.16.5 port: {@code IngameGui#renderCrosshair} uses the legacy
 * {@code RenderSystem.rotatef(angleInDegrees, x, y, z)} + {@code RenderSystem.multMatrix}
 * API instead of 1.21's {@code Matrix4fStack.rotateX/rotateY} (which take radians).
 */
@Mixin(IngameGui.class)
public class GuiMixin {

    @Shadow(aliases = {"field_73839_d"}) @Final protected Minecraft minecraft;

    @Unique
    private Quaterniond sable$getMountedOrientation() {
        final ActiveRenderInfo camera = this.minecraft.gameRenderer.getMainCamera();
        final Entity entity = camera.getEntity();
        if (entity == null) return null;

        final float pt = SableMinecraftTimerProvider.getPartialTick(this.minecraft);
        final Function<SubLevelAccess, Pose3dc> provider = SableCameraPoseHelper.poseProvider(this.minecraft.level, pt);
        return EntitySubLevelRotationHelper.getEntityOrientation(
                entity, provider, pt, EntitySubLevelRotationHelper.Type.CAMERA);
    }

    @Redirect(method = "renderCrosshair", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;rotatef(FFFF)V", ordinal = 0))
    private void sable$redirectRotateX(final float angle, final float x, final float y, final float z) {
        final Quaterniond mountedOrientation = this.sable$getMountedOrientation();
        if (mountedOrientation != null) {
            final Entity entity = this.minecraft.gameRenderer.getMainCamera().getEntity();
            final float pt = SableMinecraftTimerProvider.getPartialTick(this.minecraft);
            // RenderSystem.rotatef takes degrees in 1.16.5; camera pitch is already in degrees.
            RenderSystem.rotatef(-entity.getViewXRot(pt), x, y, z);
        } else {
            RenderSystem.rotatef(angle, x, y, z);
        }
    }

    @Redirect(method = "renderCrosshair", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;rotatef(FFFF)V", ordinal = 1))
    private void sable$redirectRotateY(final float angle, final float x, final float y, final float z) {
        final Quaterniond mountedOrientation = this.sable$getMountedOrientation();
        if (mountedOrientation != null) {
            final Entity entity = this.minecraft.gameRenderer.getMainCamera().getEntity();
            final float pt = SableMinecraftTimerProvider.getPartialTick(this.minecraft);
            RenderSystem.rotatef(entity.getViewYRot(pt), x, y, z);

            final Quaternion conjugate = new Quaternion(
                    (float) mountedOrientation.x(), (float) mountedOrientation.y(),
                    (float) mountedOrientation.z(), (float) mountedOrientation.w());
            conjugate.conj();
            RenderSystem.multMatrix(new Matrix4f(conjugate));
        } else {
            RenderSystem.rotatef(angle, x, y, z);
        }
    }

}
