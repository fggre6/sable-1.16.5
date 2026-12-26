package dev.ryanhcode.sable.mixin.plot.serialization;

/**
 * 1.16.5 has no {@code LevelChunkTicks} (block/fluid tick lists are stored directly on chunks as
 * {@code ITickList}/{@code SerializableTickList}, and plot chunks use {@code EmptyTickList}).
 * Therefore there is no 1.16.5 equivalent of the 1.21 tick-list copy mixin.
 * <p>
 * This class is intentionally not a mixin and must not be registered in sable.mixins.json.
 */
public final class LevelChunkTicksMixin {
    private LevelChunkTicksMixin() {
    }
}
