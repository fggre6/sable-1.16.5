package dev.ryanhcode.sable.mixin.camera.camera_zoom;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.SableClientConfig;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import dev.ryanhcode.sable.mixinterface.camera.camera_zoom.CameraZoomExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHelper;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHelper.class)
public class MouseHandlerMixin {

    @Shadow(aliases = {"field_198036_a"}) @Final private Minecraft minecraft;

    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerInventory;swapPaint(D)V"))
    private void sable$onScroll(final PlayerInventory instance, final double d, final Operation<Void> original) {
        final PointOfView cameraType = this.minecraft.options.getCameraType();
        if (cameraType == SableCameraTypes.SUB_LEVEL_VIEW
                || cameraType == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final CameraZoomExtension extension =
                    ((CameraZoomExtension) this.minecraft.gameRenderer.getMainCamera());

            extension.sable$setZoomAmount(
                    (float) (extension.sable$getZoomAmount() - d * SableClientConfig.ZOOM_SENSITIVITY.get()));
            return;
        }

        original.call(instance, d);
    }
}
