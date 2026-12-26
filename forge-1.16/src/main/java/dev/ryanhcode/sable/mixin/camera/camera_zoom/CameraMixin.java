package dev.ryanhcode.sable.mixin.camera.camera_zoom;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.SableMinecraftTimerProvider;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_zoom.SableCameraPoseHelper;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import dev.ryanhcode.sable.mixinterface.camera.camera_zoom.CameraZoomExtension;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import org.joml.Vector3dc;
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
import java.util.Collections;

/**
 * 1.16.5 port of the camera zoom mixin: targets ActiveRenderInfo (1.16.5 Camera),
 * whose getMaxZoom(double) returns double and whose ray-trace uses
 * RayTraceContext.BlockMode/FluidMode and Vector3d#distanceTo.
 */
@Mixin(ActiveRenderInfo.class)
public abstract class CameraMixin implements CameraZoomExtension {

    @Shadow(aliases = {"field_216790_b"})
    private IBlockReader level;
    @Shadow(aliases = {"field_216792_d"})
    private Vector3d position;
    @Shadow(aliases = {"field_216794_f"})
    @Final
    private Vector3f forwards;
    @Shadow(aliases = {"field_216791_c"})
    private Entity entity;
    @Unique
    private boolean sable$pushed = false;
    @Unique
    private float sable$zoomAmount;
    @Unique
    private float sable$interpolatedZoom;
    @Unique
    private float sable$lastInterpolatedZoom;
    @Shadow(aliases = {"func_216775_b"})
    protected abstract void setPosition(double d, double e, double f);

    @Inject(method = "tick", at = @At("HEAD"))
    private void sable$preTick(final CallbackInfo ci) {
        this.sable$lastInterpolatedZoom = this.sable$interpolatedZoom;
        this.sable$interpolatedZoom = MathHelper.lerp(0.725f, this.sable$interpolatedZoom, this.sable$zoomAmount);
    }

    @Inject(method = "setup", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ActiveRenderInfo;setPosition(DDD)V", shift = At.Shift.AFTER))
    private void sable$setup(final IBlockReader blockGetter, final Entity entity,
                             final boolean detached, final boolean mirror, final float partialTicks,
                             final CallbackInfo ci) {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW
                || minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final Entity cameraEntity = minecraft.cameraEntity;
            if (cameraEntity == null) return;
            final Entity vehicle = cameraEntity.getVehicle();

            if (vehicle != null) {
                final SubLevelAccess subLevel = Sable.HELPER.getContaining(minecraft.level, vehicle.position());

                if (subLevel instanceof ClientSubLevel) {
                    final Vector3dc pos = ((ClientSubLevel) subLevel).renderPose().position();
                    this.setPosition(pos.x(), pos.y(), pos.z());
                }
            }
        }
    }

    @Unique
    private float sable$clampZoom(final float maxZoom, final SubLevelAccess ignoredSubLevel) {
        float zoom = maxZoom;

        final float partialTick = SableMinecraftTimerProvider.getPartialTick(Minecraft.getInstance());

        final World level = this.entity.level;
        final boolean pushed = SableCameraPoseHelper.pushRenderPoseSupplier(this.level, partialTick);

        final Collection<SubLevel> ignoredChain = ignoredSubLevel instanceof SubLevel
                ? SubLevelHelper.getConnectedChain((SubLevel) ignoredSubLevel)
                : Collections.<SubLevel>emptyList();

        try {
            for (int i = 0; i < 8; i++) {
                final float offsetX = (float) ((i & 1) * 2 - 1) * 0.1F;
                final float offsetY = (float) ((i >> 1 & 1) * 2 - 1) * 0.1F;
                final float offsetZ = (float) ((i >> 2 & 1) * 2 - 1) * 0.1F;

                final Vector3d vec3 = this.position.add(offsetX, offsetY, offsetZ);
                final Vector3d vec32 = new Vector3d(
                        this.position.x - this.forwards.x() * zoom + offsetX,
                        this.position.y - this.forwards.y() * zoom + offsetY,
                        this.position.z - this.forwards.z() * zoom + offsetZ);

                final RayTraceContext clipContext = new RayTraceContext(vec3, vec32,
                        RayTraceContext.BlockMode.VISUAL, RayTraceContext.FluidMode.NONE, this.entity);
                if (clipContext instanceof ClipContextExtension) {
                    ((ClipContextExtension) clipContext).sable$setSubLevelIgnoring(ignoredChain::contains);
                }
                final BlockRayTraceResult hitResult = this.level.clip(clipContext);

                if (hitResult.getType() != RayTraceResult.Type.MISS) {
                    final float l = (float) Sable.HELPER.distanceSquaredWithSubLevels(
                            level, hitResult.getLocation(), this.position);
                    if (l < MathHelper.square(zoom)) {
                        zoom = MathHelper.sqrt(l);
                    }
                }
            }
        } finally {
            SableCameraPoseHelper.popPoseSupplier(this.level, pushed);
        }

        return zoom;
    }

    @Inject(method = "getMaxZoom", at = @At(value = "HEAD"), cancellable = true)
    private void sable$getMaxZoomHead(final double f, final CallbackInfoReturnable<Double> cir) {
        final Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW
                || minecraft.options.getCameraType() == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            final Entity cameraEntity = minecraft.cameraEntity;
            final Entity vehicle = cameraEntity == null ? null : cameraEntity.getVehicle();

            if (vehicle != null) {
                final SubLevelAccess subLevel = Sable.HELPER.getContaining(minecraft.level, vehicle.position());

                if (subLevel != null) {
                    final float partialTick = SableMinecraftTimerProvider.getPartialTick(minecraft);
                    final float zoomAmount = MathHelper.lerp(partialTick,
                            this.sable$lastInterpolatedZoom, this.sable$interpolatedZoom);

                    final BoundingBox3dc boundingBox = subLevel.boundingBox();
                    final Vector3d extents = new Vector3d(
                            boundingBox.maxX() - boundingBox.minX(),
                            boundingBox.maxY() - boundingBox.minY(),
                            boundingBox.maxZ() - boundingBox.minZ());
                    final double maxDist = extents.scale(0.5).length();
                    final double desiredDistance = Math.max(f, maxDist) * (1.75f + zoomAmount);
                    cir.setReturnValue((double) this.sable$clampZoom((float) desiredDistance, subLevel));
                    this.sable$pushed = false;
                    return;
                }
            }
        }

        final float partialTick = SableMinecraftTimerProvider.getPartialTick(minecraft);
        this.sable$pushed = SableCameraPoseHelper.pushRenderPoseSupplier(minecraft.level, partialTick);
    }

    /**
     * Vanilla 1.16.5 uses Vector3d#distanceTo(Vector3d) (linear distance) here,
     * while upstream 1.21 uses distanceToSqr; convert the squared sub-level-aware
     * distance back to a linear distance so the vanilla comparison against zoom stays valid.
     */
    @Redirect(method = "getMaxZoom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/math/vector/Vector3d;distanceTo(Lnet/minecraft/util/math/vector/Vector3d;)D"))
    private double sable$getMaxZoom(final Vector3d instance, final Vector3d vec3) {
        final World level = this.level instanceof World ? (World) this.level : Minecraft.getInstance().level;
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(level, instance, vec3));
    }

    @Inject(method = "getMaxZoom", at = @At(value = "RETURN"))
    private void sable$getMaxZoomTail(final double f, final CallbackInfoReturnable<Double> cir) {
        if (this.sable$pushed) {
            SableCameraPoseHelper.popPoseSupplier(Minecraft.getInstance().level, true);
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
