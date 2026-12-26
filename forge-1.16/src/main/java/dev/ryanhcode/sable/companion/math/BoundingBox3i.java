package dev.ryanhcode.sable.companion.math;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Contract;
import org.joml.Vector3ic;
import java.util.Iterator;

/**
 * An inclusive integer bounding box with JOML interaction.
 * @since 1.0.0
 */
@SuppressWarnings("UnstableApiUsage")
public final class BoundingBox3i implements BoundingBox3ic {
    public static final BoundingBox3ic EMPTY = new BoundingBox3i().setUnchecked(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);

    public int minX;
    public int minY;
    public int minZ;
    public int maxX;
    public int maxY;
    public int maxZ;

    public BoundingBox3i(final int minX, final int minY, final int minZ, final int maxX, final int maxY, final int maxZ) {
        this.set(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public BoundingBox3i(final BlockPos min, final BlockPos max) {
        this.set(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ());
    }

    public BoundingBox3i(final BoundingBox3ic other) {
        this.set(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }


    public BoundingBox3i() {
        this.set(0, 0, 0, 0, 0, 0);
    }

    @Contract(value = "_,_,_,_,_,_->this", mutates = "this")
    public BoundingBox3i set(final int minX, final int minY, final int minZ, final int maxX, final int maxY, final int maxZ) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);
        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
        return this;
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3i setUnchecked(final int minX, final int minY, final int minZ, final int maxX, final int maxY, final int maxZ) {
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        return this;
    }

    @Contract(value = "_->this", mutates = "this")
    public BoundingBox3i set(final BoundingBox3ic other) {
        return this.set(other.minX(), other.minY(), other.minZ(), other.maxX(), other.maxY(), other.maxZ());
    }

    @Override
    public int minX() {
        return this.minX;
    }

    @Override
    public int minY() {
        return this.minY;
    }

    @Override
    public int minZ() {
        return this.minZ;
    }

    @Override
    public int maxX() {
        return this.maxX;
    }

    @Override
    public int maxY() {
        return this.maxY;
    }

    @Override
    public int maxZ() {
        return this.maxZ;
    }

    @Contract(value = "_,_->this", mutates = "this")
    public BoundingBox3i expandTo(final Vector3ic point, final BoundingBox3i dest) {
        return this.expandTo(point.x(), point.y(), point.z(), dest);
    }

    @Contract(value = "_,_,_,_->param4", mutates = "param4")
    public BoundingBox3i expandTo(final int x, final int y, final int z, final BoundingBox3i dest) {
        dest.set(this);
        dest.maxX = Math.max(dest.maxX, x);
        dest.maxY = Math.max(dest.maxY, y);
        dest.maxZ = Math.max(dest.maxZ, z);
        dest.minX = Math.min(dest.minX, x);
        dest.minY = Math.min(dest.minY, y);
        dest.minZ = Math.min(dest.minZ, z);
        return dest;
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    public BoundingBox3i intersect(final BoundingBox3ic box, final BoundingBox3i dest) {
        dest.setUnchecked(
                Math.max(this.minX(), box.minX()),
                Math.max(this.minY(), box.minY()),
                Math.max(this.minZ(), box.minZ()),
                Math.min(this.maxX(), box.maxX()),
                Math.min(this.maxY(), box.maxY()),
                Math.min(this.maxZ(), box.maxZ()));
        return dest;
    }
}