package dev.ryanhcode.sable.sublevel.water_occlusion;

import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.water_occlusion.WaterOcclusionContainerHolder;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.util.BoundedBitVolume3i;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Stores water occlusion regions for a level. Water occlusion regions are not networked.
 */
public abstract class WaterOcclusionContainer<T extends WaterOcclusionRegion> {

    /**
     * All water occlusion regions within this level
     */
    protected final Set<T> regions = new ObjectOpenHashSet<>();

    /**
     * The level this storage is for
     */
    private final World level;

    public WaterOcclusionContainer(final World level) {
        this.level = level;
    }

    /**
     * @param level the level
     * @return the water occlusion container in a level
     */
    public static @Nullable WaterOcclusionContainer<?> getContainer(final World level) {
        if (level instanceof WaterOcclusionContainerHolder) {
            final WaterOcclusionContainerHolder holder = (WaterOcclusionContainerHolder) level;
            return holder.sable$getWaterOcclusionContainer();
        }
        return null;
    }

    /**
     * Checks if a given location is in any water-occluded regions.
     *
     * @param location the location to check
     * @return if the location is in any regions of water occlusion
     */
    public boolean isOccluded(final Vector3d location) {
        ActiveSableCompanion helper = Sable.HELPER;
        for (final T region : this.regions) {
            final BoundedBitVolume3i bitSet = region.getVolume();
            final SubLevel subLevel = helper.getContaining(this.level, bitSet.getMinBlockPos());

            final Vector3d localLocation = subLevel != null ?
                    subLevel.logicalPose().transformPositionInverse(location)
                    : location;

            if (bitSet.getOccupied(MathHelper.floor(localLocation.x), MathHelper.floor(localLocation.y), MathHelper.floor(localLocation.z))) {
                return true;
            }
        }

        return false;
    }

    /**
     * Checks if a given location is in any water-occluded regions.
     *
     * @param location the location to check
     * @return if the location is in any regions of water occlusion
     */
    @Nullable
    public T getOccludingRegion(final Vector3d location) {
        ActiveSableCompanion helper = Sable.HELPER;
        for (final T region : this.regions) {
            final BoundedBitVolume3i bitSet = region.getVolume();
            final SubLevel subLevel = helper.getContaining(this.level, bitSet.getMinBlockPos());

            final Vector3d localLocation = subLevel != null ?
                    subLevel.logicalPose().transformPositionInverse(location)
                    : location;

            if (bitSet.getOccupied(MathHelper.floor(localLocation.x), MathHelper.floor(localLocation.y), MathHelper.floor(localLocation.z))) {
                return region;
            }
        }

        return null;
    }

    public void markDirty(final BlockPos pos) {
        for (final T region : this.regions) {
            final BoundedBitVolume3i bitSet = region.getVolume();

            for (final Direction direction : Direction.values()) {
                final BlockPos rel = pos.relative(direction);
                if (bitSet.getOccupied(rel.getX(), rel.getY(), rel.getZ())) {
                    region.markDirty();
                    break;
                }
            }
        }
    }

    public abstract void removeRegion(final WaterOcclusionRegion region);

    public abstract WaterOcclusionRegion addRegion(final BoundedBitVolume3i region);

    public Set<T> getRegions() {
        return this.regions;
    }
}