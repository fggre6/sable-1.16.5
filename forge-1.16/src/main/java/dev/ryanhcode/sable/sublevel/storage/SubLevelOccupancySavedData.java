package dev.ryanhcode.sable.sublevel.storage;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;

import java.util.BitSet;

/**
 * Stores the map for which plots are occupied
 *
 * 1.16.5 adaptation: WorldSavedData uses different API than newer versions.
 * - save() takes only CompoundNBT (no HolderLookup.Provider)
 * - Loading uses DimensionSavedDataManager.computeIfAbsent() or SavedDataStorage
 */
public class SubLevelOccupancySavedData extends WorldSavedData {
    public static final String FILE_ID = "sable_sub_level_occupancy";
    private final ServerWorld level;

    public SubLevelOccupancySavedData(final ServerWorld level) {
        super(FILE_ID);
        this.level = level;
    }

    public SubLevelOccupancySavedData(final String name, final ServerWorld level) {
        super(name);
        this.level = level;
    }

    public static SubLevelOccupancySavedData getOrLoad(final ServerWorld level) {
        // 1.16.5: getDataStorage() returns SavedDataStorage
        // computeIfAbsent takes a Function<String, T> and a String name
        return level.getDataStorage().computeIfAbsent(
                () -> new SubLevelOccupancySavedData(level),
                FILE_ID);
    }

    @Override
    public void load(final CompoundNBT tag) {
        final long[] longArray = tag.getLongArray("sub_level_occupancy");

        if (longArray.length > 0) {
            final BitSet occupancyData = BitSet.valueOf(longArray);
            final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
            if (container != null) {
                final BitSet occupancy = container.getOccupancy();
                occupancy.clear();
                occupancy.or(occupancyData);
            }
        }
    }

    @Override
    public CompoundNBT save(final CompoundNBT compoundTag) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        if (container == null) {
            return compoundTag;
        }

        final BitSet occupancy = container.getOccupancy();
        final long[] longArray = occupancy.toLongArray();
        compoundTag.putLongArray("sub_level_occupancy", longArray);

        return compoundTag;
    }
}
