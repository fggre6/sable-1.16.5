package dev.ryanhcode.sable.mixin.camera.new_camera_types;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.SableMinecraftTimerProvider;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import dev.ryanhcode.sable.mixinterface.camera.camera_zoom.CameraZoomExtension;
import net.minecraft.client.GameSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.command.arguments.EntityAnchorArgument;
import net.minecraft.entity.Entity;
import net.minecraft.util.Timer;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.Color;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TranslationTextComponent;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin implements SableMinecraftTimerProvider {

    @Shadow(aliases = {"field_71474_y"})
    @Final
    public GameSettings options;

    @Shadow(aliases = {"field_71441_e"})
    @Nullable
    public ClientWorld level;

    @Shadow(aliases = {"field_175622_Z"})
    @Nullable
    public Entity cameraEntity;

    @Shadow(aliases = {"field_71439_g"})
    @Nullable
    public ClientPlayerEntity player;

    @Shadow(aliases = {"field_71460_t"}) @Final public GameRenderer gameRenderer;

    @Shadow(aliases = {"field_71428_T"}) @Final private Timer timer;

    @Override
    public float sable$getPartialTick() {
        return this.timer.partialTick;
    }

    @Inject(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/GameSettings;setCameraType(Lnet/minecraft/client/settings/PointOfView;)V",
            shift = At.Shift.BEFORE))
    private void sable$preCycleCameraType(final CallbackInfo ci) {
        if (this.player == null || this.cameraEntity == null) return;

        if (this.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final ActiveRenderInfo camera = this.gameRenderer.getMainCamera();
            ((CameraZoomExtension) camera).sable$setZoomAmount(0.0f);

            final SubLevelAccess subLevel = Sable.HELPER.getVehicleSubLevel(this.cameraEntity);

            if (subLevel != null) {
                final Vector3d globalLookDir = JOMLConversion.toMojang(
                        subLevel.logicalPose().transformNormalInverse(JOMLConversion.toJOML(this.player.getLookAngle())));
                this.player.lookAt(EntityAnchorArgument.Type.FEET, this.player.position().add(globalLookDir));
            }
        }
    }

    @Inject(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/GameSettings;setCameraType(Lnet/minecraft/client/settings/PointOfView;)V",
            shift = At.Shift.AFTER))
    public void sable$postCycleCameraType(final CallbackInfo ci) {
        if (this.player == null || this.cameraEntity == null) return;

        while (this.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW
                || this.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final SubLevelAccess subLevel = Sable.HELPER.getVehicleSubLevel(this.cameraEntity);
            if (subLevel != null) break;

            this.options.setCameraType(this.options.getCameraType().cycle());
        }

        final PointOfView cameraType = this.options.getCameraType();

        if (cameraType == SableCameraTypes.SUB_LEVEL_VIEW) {
            this.player.displayClientMessage(sable$statusMessage("camera_type.sub_level_view"), true);
        } else if (cameraType == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final SubLevelAccess subLevel = Sable.HELPER.getVehicleSubLevel(this.cameraEntity);

            // View orientation
            if (subLevel != null) {
                final Vector3d globalLookDir = JOMLConversion.toMojang(
                        subLevel.logicalPose().transformNormal(JOMLConversion.toJOML(this.player.getLookAngle())));
                this.player.lookAt(EntityAnchorArgument.Type.FEET, this.player.position().add(globalLookDir));
            }

            this.player.displayClientMessage(sable$statusMessage("camera_type.sub_level_view_unlocked"), true);
        }
    }

    private static ITextComponent sable$statusMessage(final String key) {
        return new TranslationTextComponent(key)
                .setStyle(Style.EMPTY.withColor(Color.fromRgb(0xaaaaaa)));
    }
}
