package dev.ryanhcode.sable.mixinhelpers.block_outline_render;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;

/**
 * 1.16.5 adaptation of the upstream SubLevelCamera:
 * uses Mojang {@link Quaternion}/{@link Vector3f} (1.16.5 ActiveRenderInfo has no
 * getLeftVector/getFluidInCamera/getPartialTickTime, and JOML Quaternionf#getEulerAnglesYXZ
 * is unavailable), so Euler angles fall back to the wrapped camera's rotation.
 */
@ApiStatus.Internal
public class SubLevelCamera extends ActiveRenderInfo {

    private ActiveRenderInfo renderCamera;
    private final Quaterniond inverseOrientation = new Quaterniond();
    private final Quaternion inverseOrientationMojang = new Quaternion(0.0F, 0.0F, 0.0F, 1.0F);
    private final Vector3f rotationYXZ = new Vector3f();

    // 1.16.5: BlockPos.Mutable (renamed MutableBlockPos in 1.17+).
    private final BlockPos.Mutable blockPosition = new BlockPos.Mutable();
    private Vector3d pos = Vector3d.ZERO;

    public void setCamera(final ActiveRenderInfo renderCamera) {
        this.renderCamera = renderCamera;
    }

    public void setPose(@Nullable final Pose3dc pose) {
        if (pose != null) {
            final Vector3d pos = JOMLConversion.toMojang(
                    pose.transformPositionInverse(JOMLConversion.toJOML(this.renderCamera.getPosition())));

            final Quaternion rotation = this.rotation();
            final Quaternion cameraRotation = this.renderCamera.rotation();
            rotation.set(cameraRotation.i(), cameraRotation.j(), cameraRotation.k(), cameraRotation.r());
            final Quaterniond inv = pose.orientation().invert(this.inverseOrientation);
            this.inverseOrientationMojang.set((float) inv.x(), (float) inv.y(), (float) inv.z(), (float) inv.w());
            rotation.mul(this.inverseOrientationMojang);
            rotation.normalize();

            this.blockPosition.set(pos.x, pos.y, pos.z);
            this.pos = pos;
            this.rotationYXZ.set(this.renderCamera.getXRot(), this.renderCamera.getYRot(), 0.0F);

            final Vector3f look = this.getLookVector();
            look.set(0.0F, 0.0F, -1.0F);
            look.transform(rotation);
            final Vector3f up = this.getUpVector();
            up.set(0.0F, 1.0F, 0.0F);
            up.transform(rotation);
        } else {
            this.pos = this.renderCamera.getPosition();
            this.blockPosition.set(this.pos.x, this.pos.y, this.pos.z);
            this.rotationYXZ.set(this.renderCamera.getXRot(), this.renderCamera.getYRot(), 0.0F);

            final Quaternion rotation = this.rotation();
            final Quaternion cameraRotation = this.renderCamera.rotation();
            rotation.set(cameraRotation.i(), cameraRotation.j(), cameraRotation.k(), cameraRotation.r());

            final Vector3f look = this.getLookVector();
            look.set(0.0F, 0.0F, -1.0F);
            look.transform(rotation);
            final Vector3f up = this.getUpVector();
            up.set(0.0F, 1.0F, 0.0F);
            up.transform(rotation);
        }
    }

    public void clear() {
        this.renderCamera = null;
        this.pos = Vector3d.ZERO;
    }

    @Override
    public @NotNull Vector3d getPosition() {
        return this.pos;
    }

    @Override
    public @NotNull BlockPos getBlockPosition() {
        return this.blockPosition;
    }

    @Override
    public float getXRot() {
        return this.renderCamera != null ? this.renderCamera.getXRot() : (float) (180.0 / Math.PI * -this.rotationYXZ.x());
    }

    @Override
    public float getYRot() {
        return this.renderCamera != null ? this.renderCamera.getYRot() : (float) (180.0 / Math.PI * -this.rotationYXZ.y() + 180.0);
    }

    @Override
    public @NotNull Entity getEntity() {
        return this.renderCamera.getEntity();
    }

    @Override
    public boolean isInitialized() {
        return this.renderCamera.isInitialized();
    }

    @Override
    public boolean isDetached() {
        return this.renderCamera.isDetached();
    }

    @Override
    public void reset() {
        this.renderCamera.reset();
    }

    public ActiveRenderInfo getRenderCamera() {
        return this.renderCamera;
    }
}
