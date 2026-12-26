package dev.ryanhcode.sable.mixin.camera.camera_zoom;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import dev.ryanhcode.sable.mixinterface.camera.camera_zoom.CameraZoomExtension;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.world.IBlockReader;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.world.World;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Vector3dc;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

@Mixin(Camera.class)
public abstract class CameraMixin implements CameraZoomExtension {

    @Shadow
    private IBlockReader level;
    @Shadow
    private Vector3d position;
    @Shadow
    @Final
    private Vector3f forwards;
    @Shadow
    private Entity entity;
    @Unique
    private boolean sable$pushed = false;
    @Unique
    private float sable$zoomAmount;
    @Unique
    private float sable$interpolatedZoom;
    @Unique
    private float sable$lastInterpolatedZoom;
    @Shadow
    protected abstract void setPosition(double d, double e, double f);

    @Inject(method = "tick", at = @At("HEAD"))
    private void sable$preTick(final CallbackInfo ci) {
        this.sable$lastInterpolatedZoom = this.sable$interpolatedZoom;
        this.sable$interpolatedZoom = MathHelper.lerp(0.725f, this.sable$interpolatedZoom, this.sable$zoomAmount);
    }

    @Inject(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = At.Shift.AFTER))
    private void sable$setup(final IBlockReader blockGetter, final Entity entity, final boolean bl, final boolean bl2, final float f, final CallbackInfo ci) {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW || minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final Entity cameraEntity = minecraft.cameraEntity;
            final Entity vehicle = cameraEntity.getVehicle();

            if (vehicle != null) {
                final SubLevel subLevel = Sable.HELPER.getContaining(minecraft.level, vehicle.position());

                if (subLevel instanceof ClientSubLevel) {
                    final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;
                    final Vector3dc pos = clientSubLevel.renderPose().position();
                    this.setPosition(pos.x(), pos.y(), pos.z());
                }
            }
        }
    }

    @Unique
    private float sable$clampZoom(final float maxZoom, final SubLevel ignoredSubLevel) {
        float zoom = maxZoom;

        final float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);

        final World level = this.entity.level();
        final LevelPoseProviderExtension extension = ((LevelPoseProviderExtension) this.level);
        assert extension != null;

        final Collection<SubLevel> ignoredChain = SubLevelHelper.getConnectedChain(ignoredSubLevel);

        extension.sable$pushPoseSupplier((subLevel) -> ((ClientSubLevel) subLevel).renderPose(partialTick));

        for (int i = 0; i < 8; i++) {
            final float offsetX = (float) ((i & 1) * 2 - 1);
            final float offsetY = (float) ((i >> 1 & 1) * 2 - 1);
            final float offsetZ = (float) ((i >> 2 & 1) * 2 - 1);

            final Vector3d vec3 = this.position.add(offsetX * 0.1F, offsetY * 0.1F, offsetZ * 0.1F);
            final Vector3d vec32 = vec3.add(new Vector3d(this.forwards).scale(-zoom));

            final RayTraceContext clipContext = new RayTraceContext(vec3, vec32, RayTraceContext.Block.VISUAL, RayTraceContext.Fluid.NONE, this.entity);
            ((ClipContextExtension) clipContext).sable$setSubLevelIgnoring(ignoredChain::contains);
            final RayTraceResult hitResult = this.level.clip(clipContext);

            if (hitResult.getType() != RayTraceResult.Type.MISS) {
                final float l = (float) Sable.HELPER.distanceSquaredWithSubLevels(level, hitResult.getLocation(), this.position);
                if (l < MathHelper.square(zoom)) {
                    zoom = MathHelper.sqrt(l);
                }
            }
        }

        extension.sable$popPoseSupplier();

        return zoom;
    }

    @Inject(method = "getMaxZoom", at = @At(value = "HEAD"), cancellable = true)
    private void sable$getMaxZoomHead(final float f, final CallbackInfoReturnable<Float> cir) {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW || minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final Entity cameraEntity = minecraft.cameraEntity;
            final Entity vehicle = cameraEntity.getVehicle();

            final boolean isTypeValid = vehicle != null;
            if (isTypeValid) {
                final SubLevel subLevel = Sable.HELPER.getContaining(minecraft.level, vehicle.position());

                if (subLevel != null) {
                    final float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
                    final float zoomAmount = MathHelper.lerp(partialTick, this.sable$lastInterpolatedZoom, this.sable$interpolatedZoom);

                    final BoundingBox3ic boundingBox = subLevel.getPlot().getBoundingBox();
                    final Vector3d extents = new Vector3d(boundingBox.maxX() - boundingBox.minX(), boundingBox.maxY() - boundingBox.minY(), boundingBox.maxZ() - boundingBox.minZ());
                    final double maxDist = extents.scale(0.5).length();
                    final float desiredDistance = (float) Math.max(f, maxDist) * (1.75f + zoomAmount);
                    cir.setReturnValue(this.sable$clampZoom(desiredDistance, subLevel));
                    this.sable$pushed = false;
                    return;
                }
            }
        }

        final LevelPoseProviderExtension extension = ((LevelPoseProviderExtension) minecraft.level);
        assert extension != null;
        extension.sable$pushPoseSupplier((subLevel) -> ((ClientSubLevel) subLevel).renderPose(minecraft.getTimer().getGameTimeDeltaPartialTick(false)));
        this.sable$pushed = true;
    }

    @Redirect(method = "getMaxZoom", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vector3d;distanceToSqr(Lnet/minecraft/world/phys/Vector3d;)D"))
    private double sable$getMaxZoom(final Vector3d instance, final Vector3d vec3) {
        return Sable.HELPER.distanceSquaredWithSubLevels((World) this.level, instance, vec3);
    }

    @Inject(method = "getMaxZoom", at = @At(value = "RETURN"))
    private void sable$getMaxZoomTail(final float f, final CallbackInfoReturnable<Float> cir) {
        if (this.sable$pushed) {
            final LevelPoseProviderExtension extension = ((LevelPoseProviderExtension) Minecraft.getInstance().level);
            assert extension != null;
            extension.sable$popPoseSupplier();
            this.sable$pushed = false;
        }
    }

    @Override
    public float sable$getZoomAmount() {
        return this.sable$zoomAmount;
    }

    @Override
    public void sable$setZoomAmount(final float sable$zoomAmount) {
        this.sable$zoomAmount = MathHelper.clamp(sable$zoomAmount, 0.0f, 4.0f);
    }
}