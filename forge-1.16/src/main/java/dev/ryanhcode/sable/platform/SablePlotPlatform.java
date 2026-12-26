package dev.ryanhcode.sable.platform;

import net.minecraft.world.World;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.chunk.Chunk;

public interface SablePlotPlatform {
    SablePlotPlatform INSTANCE = SablePlatformUtil.load(SablePlotPlatform.class);

    void readLightData(final CompoundNBT tag, final World level, final Chunk chunk);

    void readChunkAttachments(final CompoundNBT tag, final World level, final Chunk chunk);

    void postLoad(final CompoundNBT tag, final Chunk chunk);

    void writeLightData(final CompoundNBT tag, final World level, final Chunk chunk);

    void writeChunkAttachments(final CompoundNBT tag, final World level, final Chunk chunk);
}