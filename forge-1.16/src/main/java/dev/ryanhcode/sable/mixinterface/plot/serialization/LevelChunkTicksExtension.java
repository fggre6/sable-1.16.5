package dev.ryanhcode.sable.mixinterface.plot.serialization;

import net.minecraft.world.ITickList;

/**
 * 1.16.5: net.minecraft.world.ticks.LevelChunkTicks does not exist (added in 1.17).
 * Uses ITickList as the closest available equivalent; no mixin currently implements this interface.
 */
public interface LevelChunkTicksExtension<T> {

    void sable$copy(final ITickList<T> ticks);
}