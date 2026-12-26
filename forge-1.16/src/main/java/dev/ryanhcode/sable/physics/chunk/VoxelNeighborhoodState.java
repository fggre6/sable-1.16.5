package dev.ryanhcode.sable.physics.chunk;

import dev.ryanhcode.sable.api.block.BlockWithSubLevelCollisionCallback;
import dev.ryanhcode.sable.util.LevelAccelerator;
import it.unimi.dsi.fastutil.objects.Reference2BooleanMap;
import it.unimi.dsi.fastutil.objects.Reference2BooleanOpenHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.IBlockReader;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.block.KelpBlock;
import net.minecraft.block.MovingPistonBlock;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.Chunk;
import org.jetbrains.annotations.Nullable;
import java.util.function.BiFunction;

public enum VoxelNeighborhoodState {
    EMPTY(0x000000),
    FACE(0x8bd21c),
    EDGE(0xe9eb0b),
    CORNER(0xeb6c0b),
    INTERIOR(0x000000);

    private static final BiFunction<IBlockReader, BlockState, Boolean> IS_SOLID_MEMOIZED = new BiFunction<IBlockReader, BlockState, Boolean>() {
        private final Reference2BooleanMap<BlockState> cache = new Reference2BooleanOpenHashMap<>();

        @Override
        public Boolean apply(final IBlockReader blockGetter, final BlockState state) {
            if (this.cache.containsKey(state)) {
                return this.cache.getBoolean(state);
            }

            // TODO add the blockgetter and position as context
            if (state.isAir()) {
                this.cache.put(state, false);
                return false;
            }

            if (state.getBlock() instanceof MovingPistonBlock) {
                this.cache.put(state, true);
                return true;
            }

            final boolean notEmpty = !state.getCollisionShape(blockGetter, BlockPos.ZERO).isEmpty();
            this.cache.put(state, notEmpty);
            return notEmpty;
        }
    };

    private static final BiFunction<IBlockReader, BlockState, Boolean> IS_FULL_BLOCK = new BiFunction<IBlockReader, BlockState, Boolean>() {
        private final Reference2BooleanMap<BlockState> cache = new Reference2BooleanOpenHashMap<>();

        @Override
        public Boolean apply(final IBlockReader blockGetter, final BlockState state) {
            if (this.cache.containsKey(state)) {
                return this.cache.getBoolean(state);
            }

            // TODO add the blockgetter and position as context
            if (state.isAir()) {
                this.cache.put(state, false);
                return false;
            }

            final boolean fullBlock = state.isCollisionShapeFullBlock(blockGetter, BlockPos.ZERO);
            this.cache.put(state, fullBlock);
            return fullBlock;
        }
    };

    private final int debugColor;

    VoxelNeighborhoodState(final int debugColor) {
        this.debugColor = debugColor;
    }

    public static boolean isSolid(final IBlockReader blockGetter, final BlockPos pos, final BlockState state) {
        return IS_SOLID_MEMOIZED.apply(blockGetter, state);
    }

    public static boolean isFullBlock(final IBlockReader blockGetter, final BlockPos pos, final BlockState state) {
        return IS_FULL_BLOCK.apply(blockGetter, state);
    }

    public static boolean isLiquid(final BlockState state) {
        return state.getFluidState().isEmpty() == false || state.getBlock() instanceof KelpBlock;
    }

    public static VoxelNeighborhoodState getState(final LevelAccelerator level, final BlockPos pos, @Nullable final Chunk chunk) {
        final ChunkPos initialPos = new ChunkPos(pos);
        final BlockState state = chunk != null ? level.getBlockState(chunk, pos) : level.getBlockState(pos);

        if (isLiquid(state) || BlockWithSubLevelCollisionCallback.hasCallback(state)) {
            return CORNER;
        }

        if (!isSolid(level, pos, state)) {
            return EMPTY;
        }

        if (!isFullBlock(level, pos, state)) {
            return CORNER;
        }

        boolean allSolid = true;
        boolean cornerSolid = true;
        int bothSidesCount = 0;

        for (final Direction.Axis axis : Direction.Axis.values()) {
            final BlockPos nPos = pos.relative(Direction.get(Direction.AxisDirection.NEGATIVE, axis));
            final BlockPos pPos = pos.relative(Direction.get(Direction.AxisDirection.POSITIVE, axis));

            final BlockState nState = chunk != null && new ChunkPos(nPos).equals(initialPos) ? level.getBlockState(chunk, nPos) : level.getBlockState(nPos);
            final BlockState pState = chunk != null && new ChunkPos(pPos).equals(initialPos) ? level.getBlockState(chunk, pPos) : level.getBlockState(pPos);

            final boolean negativeSolid = isSolid(level, nPos, nState) && isFullBlock(level, nPos, nState);
            final boolean positiveSolid = isSolid(level, pPos, pState) && isFullBlock(level, pPos, pState);

            if (!negativeSolid || !positiveSolid) {
                allSolid = false;
            }

            if (negativeSolid && positiveSolid) {
                cornerSolid = false;
                bothSidesCount++;
            }
        }

        if (allSolid) {
            return INTERIOR;
        }

        if (bothSidesCount == 1) {
            return EDGE;
        }

        if (cornerSolid) {
            return CORNER;
        }

        return FACE;
    }

    public int getDebugColor() {
        return this.debugColor;
    }

    public byte byteRepresentation() {
        return (byte) this.ordinal();
    }
}