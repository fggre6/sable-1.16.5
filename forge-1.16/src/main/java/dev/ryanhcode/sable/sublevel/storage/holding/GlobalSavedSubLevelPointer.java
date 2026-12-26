package dev.ryanhcode.sable.sublevel.storage.holding;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.ChunkPos;

/**
 * A global location of sub-level storage
 * 
 * 1.16.5 adaptation: Removed Codec dependency, use simple NBT read/write methods
 */
public class GlobalSavedSubLevelPointer {
    private final ChunkPos chunkPos;
    private final short storageIndex;
    private final short subLevelIndex;

    public GlobalSavedSubLevelPointer(ChunkPos chunkPos, short storageIndex, short subLevelIndex) {
        this.chunkPos = chunkPos;
        this.storageIndex = storageIndex;
        this.subLevelIndex = subLevelIndex;
    }

    public ChunkPos chunkPos() { return this.chunkPos; }

    public short storageIndex() { return this.storageIndex; }

    public short subLevelIndex() { return this.subLevelIndex; }

    public SavedSubLevelPointer local() {
        return new SavedSubLevelPointer(this.storageIndex, this.subLevelIndex);
    }

    public static GlobalSavedSubLevelPointer read(CompoundNBT tag) {
        int chunkX = tag.getInt("chunk_x");
        int chunkZ = tag.getInt("chunk_z");
        short storageIndex = tag.getShort("storage_index");
        short subLevelIndex = tag.getShort("sub_level_index");
        return new GlobalSavedSubLevelPointer(new ChunkPos(chunkX, chunkZ), storageIndex, subLevelIndex);
    }

    public CompoundNBT write() {
        CompoundNBT tag = new CompoundNBT();
        tag.putInt("chunk_x", this.chunkPos.x);
        tag.putInt("chunk_z", this.chunkPos.z);
        tag.putShort("storage_index", this.storageIndex);
        tag.putShort("sub_level_index", this.subLevelIndex);
        return tag;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GlobalSavedSubLevelPointer that = (GlobalSavedSubLevelPointer) o;
        return storageIndex == that.storageIndex &&
                subLevelIndex == that.subLevelIndex &&
                chunkPos.equals(that.chunkPos);
    }

    @Override
    public int hashCode() {
        int result = chunkPos.hashCode();
        result = 31 * result + (int) storageIndex;
        result = 31 * result + (int) subLevelIndex;
        return result;
    }

    @Override
    public String toString() {
        return "global->[" +
                "chunkPos=" + this.chunkPos +
                ", storageIndex=" + this.storageIndex +
                ", subLevelIndex=" + this.subLevelIndex +
                ']';
    }
}