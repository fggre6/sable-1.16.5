package dev.ryanhcode.sable.companion.math;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.math.vector.Vector3i;
import org.joml.Vector3dc;

public final class JOMLConversion {
    private JOMLConversion() {
    }

    public static final org.joml.Vector3d ZERO = new org.joml.Vector3d(0, 0, 0);
    public static final org.joml.Quaterniond QUAT_IDENTITY = new org.joml.Quaterniond();

    public static org.joml.Vector3d toJOML(final Vector3d vec) {
        return new org.joml.Vector3d(vec.x, vec.y, vec.z);
    }

    public static org.joml.Vector3d toJOML(final Vector3d vec, final org.joml.Vector3d dest) {
        return dest.set(vec.x, vec.y, vec.z);
    }

    public static org.joml.Vector3d toJOML(final Vector3f vec) {
        return new org.joml.Vector3d(vec.x(), vec.y(), vec.z());
    }

    public static org.joml.Vector3d toJOML(final BlockPos pos) {
        return new org.joml.Vector3d(pos.getX(), pos.getY(), pos.getZ());
    }

    public static org.joml.Vector3d atCenterOf(final BlockPos pos) {
        return new org.joml.Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    public static org.joml.Vector3d atLowerCornerOf(final Vector3i vec) {
        return new org.joml.Vector3d(vec.getX(), vec.getY(), vec.getZ());
    }

    public static org.joml.Vector3d atLowerCornerOf(final Vector3i vec, final org.joml.Vector3d dest) {
        return dest.set(vec.getX(), vec.getY(), vec.getZ());
    }

    public static Vector3d toMojang(final Vector3dc vec) {
        return new Vector3d(vec.x(), vec.y(), vec.z());
    }

    public static Vector3f toMojangF(final Vector3dc vec) {
        return new Vector3f((float) vec.x(), (float) vec.y(), (float) vec.z());
    }

    public static org.joml.Vector3d getAABBCenter(final net.minecraft.util.math.AxisAlignedBB aabb, final org.joml.Vector3d dest) {
        return dest.set((aabb.minX + aabb.maxX) / 2.0, (aabb.minY + aabb.maxY) / 2.0, (aabb.minZ + aabb.maxZ) / 2.0);
    }

    public static org.joml.Vector3d getAABBCenter(final net.minecraft.util.math.AxisAlignedBB aabb) {
        return getAABBCenter(aabb, new org.joml.Vector3d());
    }
}