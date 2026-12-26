package dev.ryanhcode.sable.companion.math;

import net.minecraft.util.math.SectionPos;
import net.minecraft.util.math.AxisAlignedBB;
import org.jetbrains.annotations.Contract;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/**
 * An inclusive integer bounding box with JOML interaction.
 * @since 1.0.0
 */
@SuppressWarnings("UnstableApiUsage")
public interface BoundingBox3ic {
    @Contract(pure = true)
    default boolean intersects(final BoundingBox3ic other) {
        return this.intersects(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }

    @Contract(pure = true)
    default boolean intersects(final int minX, final int minY, final int minZ, final int maxX, final int maxY, final int maxZ) {
        return this.maxX() >= minX && this.maxY() >= minY && this.maxZ() >= minZ && this.minX() <= maxX && this.minY() <= maxY && this.minZ() <= maxZ;
    }

    @Contract(pure = true)
    default boolean contains(final Vector3ic point) {
        return this.contains(point.x(), point.y(), point.z());
    }

    @Contract(pure = true)
    default boolean contains(final int x, final int y, final int z) {
        return x >= this.minX() && x <= this.maxX() && y >= this.minY() && y <= this.maxY() && z >= this.minZ() && z <= this.maxZ();
    }

    @Contract(pure = true)
    default boolean contains(final Vector3dc other) {
        return other.x() >= this.minX() && other.x() <= this.maxX() + 1 && other.y() >= this.minY() && other.y() <= this.maxY() + 1 && other.z() >= this.minZ() && other.z() <= this.maxZ() + 1;
    }

    @Contract(pure = true)
    int minX();
    @Contract(pure = true)
    int minY();
    @Contract(pure = true)
    int minZ();
    @Contract(pure = true)
    int maxX();
    @Contract(pure = true)
    int maxY();
    @Contract(pure = true)
    int maxZ();

    @Contract(pure = true)
    default int width() {
        return this.maxX() - this.minX() + 1;
    }

    @Contract(pure = true)
    default int height() {
        return this.maxY() - this.minY() + 1;
    }

    @Contract(pure = true)
    default int length() {
        return this.maxZ() - this.minZ() + 1;
    }

    @Contract(pure = true)
    default int volume() {
        return (this.maxX() - this.minX() + 1) * (this.maxY() - this.minY() + 1) * (this.maxZ() - this.minZ() + 1);
    }

    @Contract(value = "_->param1", mutates = "param1")
    default Vector3i center(final Vector3i dest) {
        return dest.set((this.minX() + this.maxX()) / 2, (this.minY() + this.maxY()) / 2, (this.minZ() + this.maxZ()) / 2);
    }

    @Contract(value = "_->param1", mutates = "param1")
    default Vector3i size(final Vector3i dest) {
        return dest.set(this.maxX() - this.minX(), this.maxY() - this.minY(), this.maxZ() - this.minZ());
    }

    @Contract(value = "->new", pure = true)
    default AxisAlignedBB toAABB() {
        return new AxisAlignedBB(this.minX(), this.minY(), this.minZ(), this.maxX() + 1, this.maxY() + 1, this.maxZ() + 1);
    }

}