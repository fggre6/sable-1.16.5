package dev.ryanhcode.sable.companion.math;

import net.minecraft.util.math.AxisAlignedBB;
import org.jetbrains.annotations.Contract;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * A bounding box with JOML interaction.
 * @since 1.0.0
 */
@SuppressWarnings("UnstableApiUsage")
public interface BoundingBox3dc {
    default boolean intersects(final BoundingBox3dc other) {
        return this.intersects(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }

    default boolean intersects(final AxisAlignedBB other) {
        return this.intersects(other.minX, other.minY, other.minZ, other.maxX, other.maxY, other.maxZ);
    }

    default boolean intersects(final double minX, final double minY, final double minZ, final double maxX, final double maxY, final double maxZ) {
        return this.maxX() >= minX && this.maxY() >= minY && this.maxZ() >= minZ && this.minX() <= maxX && this.minY() <= maxY && this.minZ() <= maxZ;
    }

    default boolean contains(final Vector3dc point) {
        return this.contains(point.x(), point.y(), point.z());
    }

    default boolean contains(final double x, final double y, final double z) {
        return x >= this.minX() && x <= this.maxX() && y >= this.minY() && y <= this.maxY() && z >= this.minZ() && z <= this.maxZ();
    }

    double minX();
    double minY();
    double minZ();
    double maxX();
    double maxY();
    double maxZ();

    default double sizeX() {
        return this.maxX() - this.minX();
    }

    default double sizeY() {
        return this.maxY() - this.minY();
    }

    default double sizeZ() {
        return this.maxZ() - this.minZ();
    }

    default double volume() {
        return this.sizeX() * this.sizeY() * this.sizeZ();
    }

    default Vector3d center(final Vector3d dest) {
        return dest.set((this.minX() + this.maxX()) / 2, (this.minY() + this.maxY()) / 2, (this.minZ() + this.maxZ()) / 2);
    }

    default AxisAlignedBB toAABB() {
        return new AxisAlignedBB(this.minX(), this.minY(), this.minZ(), this.maxX(), this.maxY(), this.maxZ());
    }
}