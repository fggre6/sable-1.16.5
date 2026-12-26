package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SablePlotPlatform;
import net.minecraft.world.World;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.chunk.Chunk;

public class SablePlotPlatformImpl implements SablePlotPlatform {

    @Override
    public void readLightData(final CompoundNBT tag, final World level, final Chunk chunk) {
    }

    @Override
    public void readChunkAttachments(final CompoundNBT tag, final World level, final Chunk chunk) {
    }

    @Override
    public void postLoad(final CompoundNBT tag, final Chunk chunk) {
    }

    @Override
    public void writeLightData(final CompoundNBT tag, final World level, final Chunk chunk) {
    }

    @Override
    public void writeChunkAttachments(final CompoundNBT tag, final World level, final Chunk chunk) {
    }
}
