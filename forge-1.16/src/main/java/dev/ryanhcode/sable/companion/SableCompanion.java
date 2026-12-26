package dev.ryanhcode.sable.companion;

import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.SectionPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3dc;

import java.util.Collections;
import java.util.function.BiFunction;

/**
 * @since 1.0.0
 */
@SuppressWarnings("UnstableApiUsage")
public interface SableCompanion {
    SableCompanion INSTANCE = new SableCompanion() {
        @Override
        public Iterable<SubLevel> getAllIntersecting(World level, BoundingBox3dc bounds) {
            return Collections.emptyList();
        }

        @Override
        public @Nullable SubLevelAccess getContaining(World level, int chunkX, int chunkZ) {
            return null;
        }

        @Override
        public World getClientLevel() {
            return null;
        }

        @Override
        public org.joml.Vector3d projectOutOfSubLevel(World level, Vector3dc pos, org.joml.Vector3d dest) {
            return dest.set(pos);
        }

        @Override
        public org.joml.Vector3d projectOutOfSubLevel(World level, org.joml.Vector3d pos) {
            return new org.joml.Vector3d(pos);
        }

        @Override
        public <T, S extends SubLevelAccess> T runIncludingSubLevels(World level, org.joml.Vector3d origin, boolean shouldCheckOrigin, S subLevel, BiFunction<S, BlockPos, T> converter) {
            return converter.apply(subLevel, new BlockPos(origin.x, origin.y, origin.z));
        }

        @Override
        public <T, S extends SubLevelAccess> T runIncludingSubLevels(World level, Vector3d origin, boolean shouldCheckOrigin, S subLevel, BiFunction<S, BlockPos, T> converter) {
            return converter.apply(subLevel, new BlockPos(origin.x(), origin.y(), origin.z()));
        }

        @Override
        public @Nullable SubLevelAccess getTrackingSubLevel(Entity entity) {
            return null;
        }

        @Override
        public @Nullable SubLevelAccess getVehicleSubLevel(Entity entity) {
            return null;
        }

        @Override
        public org.joml.Vector3dc getFeetPos(Entity entity, float partialTicks, org.joml.Quaterniondc customOrientation) {
            return new org.joml.Vector3d(entity.getX(), entity.getY(), entity.getZ());
        }

        @Override
        public org.joml.Vector3d getVelocity(World level, Vector3dc pos, org.joml.Vector3d dest) {
            return dest.zero();
        }

        @Override
        public org.joml.Vector3d getVelocity(World level, SubLevelAccess subLevel, Vector3dc pos, org.joml.Vector3d dest) {
            return dest.zero();
        }

        @Override
        public org.joml.Vector3d getVelocityRelativeToAir(World level, Vector3dc pos, org.joml.Vector3d dest) {
            return dest.zero();
        }
    };

    @Contract(pure = true)
    Iterable<SubLevel> getAllIntersecting(final World level, final BoundingBox3dc bounds);

    @Contract(pure = true)
    @Nullable SubLevelAccess getContaining(final World level, final int chunkX, final int chunkZ);

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final World level, final ChunkPos chunkPos) {
        return this.getContaining(level, chunkPos.x, chunkPos.z);
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final World level, final SectionPos pos) {
        return this.getContaining(level, pos.getX(), pos.getZ());
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final World level, final Vector3i pos) {
        return this.getContaining(level, pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final World level, final Vector3d pos) {
        return this.getContaining(level, MathHelper.floor(pos.x) >> 4, MathHelper.floor(pos.z) >> 4);
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final World level, final Vector3dc pos) {
        return this.getContaining(level, MathHelper.floor(pos.x()) >> 4, MathHelper.floor(pos.z()) >> 4);
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final World level, final double blockX, final double blockZ) {
        return this.getContaining(level, MathHelper.floor(blockX) >> 4, MathHelper.floor(blockZ) >> 4);
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final Entity entity) {
        return this.getContaining(entity.level, new ChunkPos(entity.blockPosition()));
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getContaining(final TileEntity blockEntity) {
        final BlockPos pos = blockEntity.getBlockPos();
        return this.getContaining(blockEntity.getLevel(), pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final int chunkX, final int chunkZ) {
        return (ClientSubLevelAccess) this.getContaining(this.getClientLevel(), chunkX, chunkZ);
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final Vector3dc pos) {
        return this.getContainingClient(MathHelper.floor(pos.x()) >> 4, MathHelper.floor(pos.z()) >> 4);
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final Vector3d pos) {
        return this.getContainingClient(MathHelper.floor(pos.x) >> 4, MathHelper.floor(pos.z) >> 4);
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final Vector3i pos) {
        return this.getContainingClient(pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final ChunkPos chunkPos) {
        return this.getContainingClient(chunkPos.x, chunkPos.z);
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final Entity entity) {
        return this.getContainingClient(new ChunkPos(entity.blockPosition()));
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final TileEntity blockEntity) {
        final BlockPos pos = blockEntity.getBlockPos();
        return this.getContainingClient(pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Contract(pure = true)
    default @Nullable ClientSubLevelAccess getContainingClient(final double blockX, final double blockZ) {
        return this.getContainingClient(MathHelper.floor(blockX) >> 4, MathHelper.floor(blockZ) >> 4);
    }

    World getClientLevel();

    @Contract(value = "_,_,_->param3", mutates = "param3")
    org.joml.Vector3d projectOutOfSubLevel(final World level, final Vector3dc pos, final org.joml.Vector3d dest);

    @Contract(value = "_,_->new", pure = true)
    org.joml.Vector3d projectOutOfSubLevel(final World level, final org.joml.Vector3d pos);

    @Contract(value = "_,_->new", pure = true)
    default org.joml.Vector3d projectOutOfSubLevel(final World level, final Vector3d pos) {
        return this.projectOutOfSubLevel(level, new org.joml.Vector3d(pos.x, pos.y, pos.z));
    }

    @Nullable
    @Contract(pure = true)
    <T, S extends SubLevelAccess> T runIncludingSubLevels(final World level, final org.joml.Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<@Nullable S, BlockPos, T> converter);

    @Nullable
    @Contract(pure = true)
    <T, S extends SubLevelAccess> T runIncludingSubLevels(final World level, final Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<@Nullable S, BlockPos, T> converter);

    @Contract(pure = true)
    default <S extends SubLevelAccess> boolean findIncludingSubLevels(final World level, final org.joml.Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<S, BlockPos, Boolean> converter) {
        return Boolean.TRUE.equals(
                this.runIncludingSubLevels(
                        level, origin, shouldCheckOrigin, subLevel,
                        (candidateSublevel, pos) -> Boolean.TRUE.equals(converter.apply(candidateSublevel, pos)) ? true : null
                )
        );
    }

    @Contract(pure = true)
    default <S extends SubLevelAccess> boolean findIncludingSubLevels(final World level, final Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<S, BlockPos, Boolean> converter) {
        return Boolean.TRUE.equals(
                this.runIncludingSubLevels(
                        level, origin, shouldCheckOrigin, subLevel,
                        (candidateSublevel, pos) -> Boolean.TRUE.equals(converter.apply(candidateSublevel, pos)) ? true : null
                )
        );
    }

    @Contract(pure = true)
    default boolean isInPlotGrid(final World level, final int chunkX, final int chunkZ) {
        return this.getContaining(level, chunkX, chunkZ) != null;
    }

    @Contract(pure = true)
    default double distanceSquaredWithSubLevels(final World level, final Vector3dc a, final Vector3dc b) {
        final org.joml.Vector3d projectedA = this.projectOutOfSubLevel(level, a, new org.joml.Vector3d());
        final org.joml.Vector3d projectedB = this.projectOutOfSubLevel(level, b, new org.joml.Vector3d());
        return projectedA.distanceSquared(projectedB);
    }

    @Contract(pure = true)
    default double distanceSquaredWithSubLevels(final World level, final Vector3d a, final Vector3d b) {
        return this.distanceSquaredWithSubLevels(level, new org.joml.Vector3d(a.x, a.y, a.z), new org.joml.Vector3d(b.x, b.y, b.z));
    }

    @Contract(pure = true)
    default double distanceSquaredWithSubLevels(final World level, final Vector3dc a, final double bX, final double bY, final double bZ) {
        return this.distanceSquaredWithSubLevels(level, a, new org.joml.Vector3d(bX, bY, bZ));
    }

    @Contract(pure = true)
    default double distanceSquaredWithSubLevels(final World level, final Vector3d a, final double bX, final double bY, final double bZ) {
        return this.distanceSquaredWithSubLevels(level, new org.joml.Vector3d(a.x, a.y, a.z), new org.joml.Vector3d(bX, bY, bZ));
    }

    @Contract(pure = true)
    default double distanceSquaredWithSubLevels(final World level, final double aX, final double aY, final double aZ, final double bX, final double bY, final double bZ) {
        return this.distanceSquaredWithSubLevels(level, new org.joml.Vector3d(aX, aY, aZ), new org.joml.Vector3d(bX, bY, bZ));
    }

    @Contract(pure = true)
    default double rectilinearDistanceWithSubLevels(final World level, final Vector3dc a, final Vector3dc b) {
        final org.joml.Vector3d projectedA = this.projectOutOfSubLevel(level, a, new org.joml.Vector3d());
        final org.joml.Vector3d projectedB = this.projectOutOfSubLevel(level, b, new org.joml.Vector3d());
        final double d0 = Math.abs(projectedB.x - projectedA.x);
        final double d1 = Math.abs(projectedB.y - projectedA.y);
        final double d2 = Math.abs(projectedB.z - projectedA.z);
        return Math.max(d0, Math.max(d1, d2));
    }

    @Contract(pure = true)
    default double rectilinearDistanceWithSubLevels(final World level, final Vector3d a, final Vector3d b) {
        return this.rectilinearDistanceWithSubLevels(level, new org.joml.Vector3d(a.x, a.y, a.z), new org.joml.Vector3d(b.x, b.y, b.z));
    }

    @Contract(pure = true)
    default double rectilinearDistanceWithSubLevels(final World level, final Vector3dc a, final double bX, final double bY, final double bZ) {
        return this.rectilinearDistanceWithSubLevels(level, a, new org.joml.Vector3d(bX, bY, bZ));
    }

    @Contract(pure = true)
    default double rectilinearDistanceWithSubLevels(final World level, final Vector3d a, final double bX, final double bY, final double bZ) {
        return this.rectilinearDistanceWithSubLevels(level, new org.joml.Vector3d(a.x, a.y, a.z), new org.joml.Vector3d(bX, bY, bZ));
    }

    @Contract(pure = true)
    default double rectilinearDistanceWithSubLevels(final World level, final double aX, final double aY, final double aZ, final double bX, final double bY, final double bZ) {
        return this.rectilinearDistanceWithSubLevels(level, new org.joml.Vector3d(aX, aY, aZ), new org.joml.Vector3d(bX, bY, bZ));
    }

    @Contract(pure = true)
    @Nullable SubLevelAccess getTrackingSubLevel(final Entity entity);

    @Contract(pure = true)
    @Nullable SubLevelAccess getVehicleSubLevel(final Entity entity);

    @Contract(pure = true)
    default @Nullable SubLevelAccess getTrackingOrVehicleSubLevel(final Entity entity) {
        SubLevelAccess trackingSubLevel = this.getTrackingSubLevel(entity);
        if (trackingSubLevel == null) {
            trackingSubLevel = this.getVehicleSubLevel(entity);
        }
        return trackingSubLevel;
    }

    @Contract(pure = true)
    default @Nullable SubLevelAccess getLastTrackingSubLevel(final Entity entity) {
        return null;
    }

    @Contract(pure = true)
    org.joml.Vector3dc getFeetPos(final Entity entity, final float partialTicks, final org.joml.Quaterniondc customOrientation);

    @Contract(pure = true)
    default org.joml.Vector3d getFeetPos(final Entity entity, final float distanceDown) {
        final org.joml.Quaterniondc orientation = null;
        return new org.joml.Vector3d(this.getFeetPos(entity, distanceDown, orientation));
    }

    @Contract(pure = true)
    default org.joml.Vector3d getEyePositionInterpolated(final Entity entity, final float partialTicks) {
        return new org.joml.Vector3d(entity.getX(), entity.getEyeY(), entity.getZ());
    }

    @Contract(value = "_,_,_->param3", mutates = "param3")
    org.joml.Vector3d getVelocity(final World level, final Vector3dc pos, final org.joml.Vector3d dest);

    @Contract(value = "_,_->new", pure = true)
    default org.joml.Vector3d getVelocity(final World level, final org.joml.Vector3d pos) {
        return this.getVelocity(level, pos, new org.joml.Vector3d());
    }

    @Contract(value = "_,_->new", pure = true)
    default org.joml.Vector3d getVelocity(final World level, final Vector3d pos) {
        return this.getVelocity(level, new org.joml.Vector3d(pos.x, pos.y, pos.z), new org.joml.Vector3d());
    }

    @Contract(value = "_,_,_,_->param4", mutates = "param4")
    org.joml.Vector3d getVelocity(final World level, final SubLevelAccess subLevel, final Vector3dc pos, final org.joml.Vector3d dest);

    @Contract(value = "_,_,_->new", pure = true)
    default org.joml.Vector3d getVelocity(final World level, final SubLevelAccess subLevel, final org.joml.Vector3d pos) {
        return this.getVelocity(level, subLevel, pos, new org.joml.Vector3d());
    }

    @Contract(value = "_,_,_->new", pure = true)
    default org.joml.Vector3d getVelocity(final World level, final SubLevelAccess subLevel, final Vector3d pos) {
        return this.getVelocity(level, subLevel, new org.joml.Vector3d(pos.x, pos.y, pos.z), new org.joml.Vector3d());
    }

    @Contract(value = "_,_,_->param3", mutates = "param3")
    org.joml.Vector3d getVelocityRelativeToAir(final World level, final Vector3dc pos, final org.joml.Vector3d dest);

    @Contract(value = "_,_->new", pure = true)
    default org.joml.Vector3d getVelocityRelativeToAir(final World level, final org.joml.Vector3d pos) {
        return this.getVelocityRelativeToAir(level, pos, new org.joml.Vector3d());
    }

    @Contract(value = "_,_->new", pure = true)
    default org.joml.Vector3d getVelocityRelativeToAir(final World level, final Vector3d pos) {
        return this.getVelocityRelativeToAir(level, new org.joml.Vector3d(pos.x, pos.y, pos.z), new org.joml.Vector3d());
    }
}
