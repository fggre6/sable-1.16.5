package dev.ryanhcode.sable.companion.math;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.util.math.AxisAlignedBB;
import org.jetbrains.annotations.Contract;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.joml.Vector3dc;

/**
 * A bounding box with JOML interaction.
 * @since 1.0.0
 */
@SuppressWarnings("UnstableApiUsage")
public final class BoundingBox3d implements BoundingBox3dc {
    public static final BoundingBox3d EMPTY = new BoundingBox3d(0, 0, 0, 0, 0, 0);

    public double minX;
    public double minY;
    public double minZ;
    public double maxX;
    public double maxY;
    public double maxZ;

    public BoundingBox3d(final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ) {
        this.set(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public BoundingBox3d(final BoundingBox3dc other) {
        this.set(other);
    }

    public BoundingBox3d(final AxisAlignedBB aabb) {
        this.set(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ);
    }

    public BoundingBox3d(final org.joml.Vector3d min, final org.joml.Vector3d max) {
        this.set(min.x, min.y, min.z, max.x, max.y, max.z);
    }

    public BoundingBox3d(final BlockPos pos) {
        this.set(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0);
    }

    public BoundingBox3d() {
        this.set(0, 0, 0, 0, 0, 0);
    }

    @Contract(value = "_,_,_,_,_,_->this", mutates = "this")
    public BoundingBox3d set(final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
        return this;
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3d set(final BoundingBox3dc other) {
        return this.set(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3d set(final AxisAlignedBB aabb) {
        return this.set(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ);
    }

    @Override
    public double minX() {
        return this.minX;
    }

    @Override
    public double minY() {
        return this.minY;
    }

    @Override
    public double minZ() {
        return this.minZ;
    }

    @Override
    public double maxX() {
        return this.maxX;
    }

    @Override
    public double maxY() {
        return this.maxY;
    }

    @Override
    public double maxZ() {
        return this.maxZ;
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3d expandTo(final Vector3dc point) {
        this.minX = Math.min(this.minX, point.x());
        this.minY = Math.min(this.minY, point.y());
        this.minZ = Math.min(this.minZ, point.z());
        this.maxX = Math.max(this.maxX, point.x());
        this.maxY = Math.max(this.maxY, point.y());
        this.maxZ = Math.max(this.maxZ, point.z());
        return this;
    }

    @Contract(value = "_,_,_->this", mutates = "this")
    public BoundingBox3d expandTo(final double x, final double y, final double z) {
        this.minX = Math.min(this.minX, x);
        this.minY = Math.min(this.minY, y);
        this.minZ = Math.min(this.minZ, z);
        this.maxX = Math.max(this.maxX, x);
        this.maxY = Math.max(this.maxY, y);
        this.maxZ = Math.max(this.maxZ, z);
        return this;
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3d expand(final double amount) {
        this.minX -= amount;
        this.minY -= amount;
        this.minZ -= amount;
        this.maxX += amount;
        this.maxY += amount;
        this.maxZ += amount;
        return this;
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3d expandTo(final BoundingBox3dc other) {
        this.minX = Math.min(this.minX, other.minX());
        this.minY = Math.min(this.minY, other.minY());
        this.minZ = Math.min(this.minZ, other.minZ());
        this.maxX = Math.max(this.maxX, other.maxX());
        this.maxY = Math.max(this.maxY, other.maxY());
        this.maxZ = Math.max(this.maxZ, other.maxZ());
        return this;
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3d transform(final Pose3dc pose) {
        return transformInternal(pose, false);
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    public BoundingBox3d transform(final Pose3dc pose, final BoundingBox3d dest) {
        return dest.set(this).transformInternal(pose, false);
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3d transformInverse(final Pose3dc pose) {
        return transformInternal(pose, true);
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    public BoundingBox3d transformInverse(final Pose3dc pose, final BoundingBox3d dest) {
        return dest.set(this).transformInternal(pose, true);
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    public BoundingBox3d transform(final Matrix4dc matrix, final BoundingBox3d dest) {
        dest.set(this);
        final org.joml.Vector3d corner = new org.joml.Vector3d();
        double nMinX = Double.MAX_VALUE, nMinY = Double.MAX_VALUE, nMinZ = Double.MAX_VALUE;
        double nMaxX = -Double.MAX_VALUE, nMaxY = -Double.MAX_VALUE, nMaxZ = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            corner.set(
                    (i & 1) == 0 ? dest.minX : dest.maxX,
                    (i & 2) == 0 ? dest.minY : dest.maxY,
                    (i & 4) == 0 ? dest.minZ : dest.maxZ);
            matrix.transformPosition(corner);
            nMinX = Math.min(nMinX, corner.x); nMinY = Math.min(nMinY, corner.y); nMinZ = Math.min(nMinZ, corner.z);
            nMaxX = Math.max(nMaxX, corner.x); nMaxY = Math.max(nMaxY, corner.y); nMaxZ = Math.max(nMaxZ, corner.z);
        }
        dest.minX = nMinX; dest.minY = nMinY; dest.minZ = nMinZ;
        dest.maxX = nMaxX; dest.maxY = nMaxY; dest.maxZ = nMaxZ;
        return dest;
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    public BoundingBox3d expand(final double amount, final BoundingBox3d dest) {
        return dest.set(this.minX - amount, this.minY - amount, this.minZ - amount, this.maxX + amount, this.maxY + amount, this.maxZ + amount);
    }

    @Contract(value = "_,_,_,_->param4", mutates = "param4")
    public BoundingBox3d move(final double x, final double y, final double z, final BoundingBox3d dest) {
        return dest.set(this.minX + x, this.minY + y, this.minZ + z, this.maxX + x, this.maxY + y, this.maxZ + z);
    }

    private BoundingBox3d transformInternal(final Pose3dc pose, final boolean inverse) {
        final org.joml.Vector3d corner = new org.joml.Vector3d();
        double nMinX = Double.MAX_VALUE, nMinY = Double.MAX_VALUE, nMinZ = Double.MAX_VALUE;
        double nMaxX = -Double.MAX_VALUE, nMaxY = -Double.MAX_VALUE, nMaxZ = -Double.MAX_VALUE;

        for (int i = 0; i < 8; i++) {
            corner.set(
                    (i & 1) == 0 ? this.minX : this.maxX,
                    (i & 2) == 0 ? this.minY : this.maxY,
                    (i & 4) == 0 ? this.minZ : this.maxZ);
            if (inverse) {
                pose.transformPositionInverse(corner, corner);
            } else {
                pose.transformPosition(corner, corner);
            }
            nMinX = Math.min(nMinX, corner.x);
            nMinY = Math.min(nMinY, corner.y);
            nMinZ = Math.min(nMinZ, corner.z);
            nMaxX = Math.max(nMaxX, corner.x);
            nMaxY = Math.max(nMaxY, corner.y);
            nMaxZ = Math.max(nMaxZ, corner.z);
        }

        this.minX = nMinX; this.minY = nMinY; this.minZ = nMinZ;
        this.maxX = nMaxX; this.maxY = nMaxY; this.maxZ = nMaxZ;
        return this;
    }
}