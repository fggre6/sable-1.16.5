package dev.ryanhcode.sable.sublevel.storage.holding;

public class SavedSubLevelPointer {
    private final short storageIndex;
    private final short subLevelIndex;

    public SavedSubLevelPointer(short storageIndex, short subLevelIndex) {
        this.storageIndex = storageIndex;
        this.subLevelIndex = subLevelIndex;
    }

    public short storageIndex() { return this.storageIndex; }

    public short subLevelIndex() { return this.subLevelIndex; }


    public int packed() {
        return (this.storageIndex << 16) | (this.subLevelIndex & 0xFFFF);
    }

    public static SavedSubLevelPointer unpack(final int packed) {
        final short storageIndex = (short) (packed >> 16);
        final short subLevelIndex = (short) (packed & 0xFFFF);
        return new SavedSubLevelPointer(storageIndex, subLevelIndex);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (o == null || this.getClass() != o.getClass()) return false;
        final SavedSubLevelPointer that = (SavedSubLevelPointer) o;
        return this.storageIndex == that.storageIndex && this.subLevelIndex == that.subLevelIndex;
    }

    @Override
    public int hashCode() {
        int result = this.storageIndex;
        result = 31 * result + this.subLevelIndex;
        return result;
    }

    @Override
    public String toString() {
        return "local->[" +
                "storageIndex=" + this.storageIndex +
                ", subLevelIndex=" + this.subLevelIndex +
                ']';
    }
}