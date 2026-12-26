package dev.ryanhcode.sable;

import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.util.SableDistUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.SectionPos;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * The default Sable companion for when Sable is loaded
 */
public class ActiveSableCompanion implements SableCompanion {

    @Override
    public Iterable<SubLevel> getAllIntersecting(final World level, final BoundingBox3dc bounds) {
        if (!(level instanceof SubLevelContainerHolder)) {
            return Collections.emptyList();
        }

        final SubLevelContainerHolder holder = (SubLevelContainerHolder) level;
        final SubLevelContainer plotContainer = holder.sable$getPlotContainer();

        // Physics system integration disabled in 1.16.5 port - use fallback
        return plotContainer.queryIntersecting(bounds);
    }

    @Override
    public @Nullable SubLevel getContaining(final World level, final int chunkX, final int chunkZ) {
        if (!(level instanceof SubLevelContainerHolder)) {
            return null;
        }

        final SubLevelContainer container = ((SubLevelContainerHolder) level).sable$getPlotContainer();
        if (container == null) {
            return null;
        }

        final LevelPlot plot = container.getPlot(chunkX, chunkZ);
        return plot != null ? plot.getSubLevel() : null;
    }

    @Override
    public @Nullable SubLevel getContaining(final World level, final ChunkPos chunkPos) {
        return this.getContaining(level, chunkPos.x, chunkPos.z);
    }

    @Override
    public @Nullable SubLevel getContaining(final World level, final SectionPos pos) {
        return this.getContaining(level, pos.getX(), pos.getZ());
    }

    @Override
    public @Nullable SubLevel getContaining(final World level, final Vector3i pos) {
        return this.getContaining(level, pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Override
    public @Nullable SubLevel getContaining(final World level, final Vector3d pos) {
        return this.getContaining(level, MathHelper.floor(pos.x()) >> 4, MathHelper.floor(pos.z()) >> 4);
    }

    @Override
    public @Nullable SubLevel getContaining(final World level, final Vector3dc pos) {
        return this.getContaining(level, MathHelper.floor(pos.x()) >> 4, MathHelper.floor(pos.z()) >> 4);
    }

    @Override
    public @Nullable SubLevel getContaining(final World level, final double blockX, final double blockZ) {
        return this.getContaining(level, MathHelper.floor(blockX) >> 4, MathHelper.floor(blockZ) >> 4);
    }

    @Override
    public @Nullable SubLevel getContaining(final Entity entity) {
        final ChunkPos chunkPos = new ChunkPos(entity.blockPosition());
        return this.getContaining(entity.level, chunkPos.x, chunkPos.z);
    }

    @Override
    public @Nullable SubLevel getContaining(final TileEntity blockEntity) {
        final BlockPos pos = blockEntity.getBlockPos();
        return this.getContaining(blockEntity.getLevel(), pos.getX() >> 4, pos.getZ() >> 4);
    }

    // getContainingClient methods removed - ClientSubLevel not ported in 1.16.5
    // Uses SableCompanion default implementation (returns null via getClientLevel)

    @Override
    public org.joml.Vector3d projectOutOfSubLevel(final World level, final Vector3dc pos, final org.joml.Vector3d dest) {
        final SubLevel subLevel = this.getContaining(level, pos);

        if (subLevel == null) return dest.set(pos);

        final Pose3dc pose;
        if (level instanceof LevelPoseProviderExtension) {
            final LevelPoseProviderExtension extension = (LevelPoseProviderExtension) level;
            pose = extension.sable$getPose(subLevel);
        } else {
            pose = subLevel.logicalPose();
        }

        return pose.transformPosition(pos, dest);
    }

    @Override
    public org.joml.Vector3d projectOutOfSubLevel(final World level, final org.joml.Vector3d pos) {
        return this.projectOutOfSubLevel(level, JOMLConversion.toMojang(pos));
    }

    @Override
    public org.joml.Vector3d projectOutOfSubLevel(final World level, final Vector3d pos) {
        final SubLevel subLevel = this.getContaining(level, pos);

        if (subLevel == null) return JOMLConversion.toJOML(pos);

        final Pose3dc pose;
        if (level instanceof LevelPoseProviderExtension) {
            final LevelPoseProviderExtension extension = (LevelPoseProviderExtension) level;
            pose = extension.sable$getPose(subLevel);
        } else {
            pose = subLevel.logicalPose();
        }

        return pose.transformPosition(JOMLConversion.toJOML(pos));
    }

    @Override
    public @Nullable <T, S extends SubLevelAccess> T runIncludingSubLevels(final World level, final org.joml.Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<S, BlockPos, T> converter) {
        return this.runIncludingSubLevels(level, JOMLConversion.toMojang(origin), shouldCheckOrigin, subLevel, converter);
    }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable <T, S extends SubLevelAccess> T runIncludingSubLevels(final World level, final Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<S, BlockPos, T> converter) {
        final BlockPos.Mutable mutableBlockPos = new BlockPos.Mutable(origin.x(), origin.y(), origin.z());
        final org.joml.Vector3d mutablePos = JOMLConversion.toJOML(origin);
        T test;

        // Initial test
        if (shouldCheckOrigin) {
            test = converter.apply(subLevel, mutableBlockPos.immutable());
            if (test != null)
                return test;
        }

        // Test projectedPos
        if (subLevel != null) {
            subLevel.logicalPose().transformPosition(mutablePos);
            mutableBlockPos.set(mutablePos.x, mutablePos.y, mutablePos.z);

            test = converter.apply(null, mutableBlockPos.immutable());
            if (test != null)
                return test;
        }

        final org.joml.Vector3d copyPos = new org.joml.Vector3d(mutablePos);

        // Test other sub-level plots
        final Iterable<SubLevel> subLevels = this.getAllIntersecting(level, new BoundingBox3d(new BlockPos(MathHelper.floor(mutablePos.x), MathHelper.floor(mutablePos.y), MathHelper.floor(mutablePos.z))));
        for (final SubLevel otherSubLevel : subLevels) {
            if (otherSubLevel == subLevel) // Ignore sub-level if it has already been checked
                continue;

            mutablePos.set(copyPos.x, copyPos.y, copyPos.z);

            otherSubLevel.logicalPose().transformPositionInverse(mutablePos);
            mutableBlockPos.set(mutablePos.x, mutablePos.y, mutablePos.z);

            test = converter.apply((S) otherSubLevel, mutableBlockPos.immutable());
            if (test != null)
                return test;
        }

        return null; // Return null if no valid position was found
    }

    @Override
    public <S extends SubLevelAccess> boolean findIncludingSubLevels(final World level, final org.joml.Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<S, BlockPos, Boolean> converter) {
        return this.findIncludingSubLevels(level, JOMLConversion.toMojang(origin), shouldCheckOrigin, subLevel, converter);
    }

    @Override
    public <S extends SubLevelAccess> boolean findIncludingSubLevels(final World level, final Vector3d origin, final boolean shouldCheckOrigin, @Nullable final S subLevel, final BiFunction<S, BlockPos, Boolean> converter) {
        return Boolean.TRUE.equals(
                this.runIncludingSubLevels(
                        level, origin, shouldCheckOrigin, subLevel,
                        (candidateSublevel, pos) -> Boolean.TRUE.equals(converter.apply(candidateSublevel, pos)) ? true : null //Null is treated as false as a fallback
                )
        );
    }

    @Override
    public double distanceSquaredWithSubLevels(final World level, final Vector3dc a, final Vector3dc b) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, a, new org.joml.Vector3d());
        final Vector3dc globalB = this.projectOutOfSubLevel(level, b, new org.joml.Vector3d());

        return globalA.distanceSquared(globalB);
    }

    @Override
    public double distanceSquaredWithSubLevels(final World level, final Vector3d a, final Vector3d b) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, JOMLConversion.toJOML(a));
        final Vector3dc globalB = this.projectOutOfSubLevel(level, JOMLConversion.toJOML(b));

        return globalA.distanceSquared(globalB);
    }

    @Override
    public double distanceSquaredWithSubLevels(final World level, final Vector3dc a, final double bX, final double bY, final double bZ) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, a, new org.joml.Vector3d());
        final Vector3dc globalB = this.projectOutOfSubLevel(level, new org.joml.Vector3d(bX, bY, bZ));

        return globalA.distanceSquared(globalB);
    }

    @Override
    public double distanceSquaredWithSubLevels(final World level, final Vector3d a, final double bX, final double bY, final double bZ) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, JOMLConversion.toJOML(a));
        final Vector3dc globalB = this.projectOutOfSubLevel(level, new org.joml.Vector3d(bX, bY, bZ));

        return globalA.distanceSquared(globalB);
    }

    @Override
    public double distanceSquaredWithSubLevels(final World level, final double aX, final double aY, final double aZ, final double bX, final double bY, final double bZ) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, new org.joml.Vector3d(aX, aY, aZ));
        final Vector3dc globalB = this.projectOutOfSubLevel(level, new org.joml.Vector3d(bX, bY, bZ));

        return globalA.distanceSquared(globalB);
    }

    private static double rectilinearDistance(final Vector3dc a, final Vector3dc b) {
        final double d0 = Math.abs(b.x() - a.x());
        final double d1 = Math.abs(b.y() - a.y());
        final double d2 = Math.abs(b.z() - a.z());
        return Math.max(d0, Math.max(d1, d2));
    }

    @Override
    public double rectilinearDistanceWithSubLevels(final World level, final Vector3dc a, final Vector3dc b) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, a, new org.joml.Vector3d());
        final Vector3dc globalB = this.projectOutOfSubLevel(level, b, new org.joml.Vector3d());

        return rectilinearDistance(globalA, globalB);
    }

    @Override
    public double rectilinearDistanceWithSubLevels(final World level, final Vector3d a, final Vector3d b) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, JOMLConversion.toJOML(a));
        final Vector3dc globalB = this.projectOutOfSubLevel(level, JOMLConversion.toJOML(b));

        return rectilinearDistance(globalA, globalB);
    }

    @Override
    public double rectilinearDistanceWithSubLevels(final World level, final Vector3dc a, final double bX, final double bY, final double bZ) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, a, new org.joml.Vector3d());
        final Vector3dc globalB = this.projectOutOfSubLevel(level, new org.joml.Vector3d(bX, bY, bZ));

        return rectilinearDistance(globalA, globalB);
    }

    @Override
    public double rectilinearDistanceWithSubLevels(final World level, final Vector3d a, final double bX, final double bY, final double bZ) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, JOMLConversion.toJOML(a));
        final Vector3dc globalB = this.projectOutOfSubLevel(level, new org.joml.Vector3d(bX, bY, bZ));

        return rectilinearDistance(globalA, globalB);
    }

    @Override
    public double rectilinearDistanceWithSubLevels(final World level, final double aX, final double aY, final double aZ, final double bX, final double bY, final double bZ) {
        final Vector3dc globalA = this.projectOutOfSubLevel(level, new org.joml.Vector3d(aX, aY, aZ));
        final Vector3dc globalB = this.projectOutOfSubLevel(level, new org.joml.Vector3d(bX, bY, bZ));

        return rectilinearDistance(globalA, globalB);
    }

    @Override
    public org.joml.Vector3d getVelocity(final World level, final Vector3dc pos, final org.joml.Vector3d dest) {
        final SubLevel subLevel = this.getContaining(level, pos);

        if (subLevel == null) return dest.zero();

        return this.getVelocity(level, subLevel, pos, dest);
    }

    @Override
    public org.joml.Vector3d getVelocity(final World level, final org.joml.Vector3d pos) {
        return this.getVelocity(level, pos, new org.joml.Vector3d());
    }

    @Override
    public org.joml.Vector3d getVelocity(final World level, final Vector3d pos) {
        return this.getVelocity(level, JOMLConversion.toJOML(pos), new org.joml.Vector3d());
    }

    @Override
    public org.joml.Vector3d getVelocity(final World level, final SubLevelAccess subLevel, final Vector3dc pos, final org.joml.Vector3d dest) {
        final Pose3dc pose = subLevel.logicalPose();

        // Physics system (RigidBodyHandle) not ported in 1.16.5 - use pose-difference fallback
        // This uses dest to store the transformed position in, then immediately stores the real value after
        return pose.transformPosition(pos, new org.joml.Vector3d())
                .sub(subLevel.lastPose().transformPosition(pos, dest), dest)
                .mul(20.0);
    }

    @Override
    public org.joml.Vector3d getVelocity(final World level, final SubLevelAccess subLevel, final org.joml.Vector3d pos) {
        return this.getVelocity(level, subLevel, pos, new org.joml.Vector3d());
    }

    @Override
    public org.joml.Vector3d getVelocity(final World level, final SubLevelAccess subLevel, final Vector3d pos) {
        return this.getVelocity(level, subLevel, JOMLConversion.toJOML(pos), new org.joml.Vector3d());
    }

    @Override
    public org.joml.Vector3d getVelocityRelativeToAir(final World level, final Vector3dc pos, final org.joml.Vector3d dest) {
        return SubLevelHelper.getVelocityRelativeToAir(level, pos, dest);
    }

    @Override
    public org.joml.Vector3d getVelocityRelativeToAir(final World level, final org.joml.Vector3d pos) {
        return SubLevelHelper.getVelocityRelativeToAir(level, pos, new org.joml.Vector3d());
    }

    @Override
    public org.joml.Vector3d getVelocityRelativeToAir(final World level, final Vector3d pos) {
        return SubLevelHelper.getVelocityRelativeToAir(level, JOMLConversion.toJOML(pos), new org.joml.Vector3d());
    }

    @Override
    public boolean isInPlotGrid(final World level, final int chunkX, final int chunkZ) {
        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        return container != null && container.inBounds(chunkX, chunkZ);
    }

    @Override
    public @Nullable SubLevel getTrackingSubLevel(final Entity entity) {
        return ((EntityMovementExtension) entity).sable$getTrackingSubLevel();
    }

    @Override
    public @Nullable SubLevel getLastTrackingSubLevel(final Entity entity) {
        final UUID uuid = ((EntityMovementExtension) entity).sable$getLastTrackingSubLevelID();
        if (uuid != null) {
            final SubLevelContainer container = SubLevelContainer.getContainer(entity.level);
            return container.getSubLevel(uuid);
        }
        return null;
    }

    @Override
    public @Nullable SubLevel getTrackingOrVehicleSubLevel(final Entity entity) {
        SubLevel trackingSubLevel = this.getTrackingSubLevel(entity);

        if (trackingSubLevel == null) {
            trackingSubLevel = this.getVehicleSubLevel(entity);
        }

        return trackingSubLevel;
    }

    @Override
    public @Nullable SubLevel getVehicleSubLevel(final Entity entity) {
        if (entity.getVehicle() != null) {
            return this.getContaining(entity.getVehicle());
        }

        return null;
    }

    @Override
    public @NotNull org.joml.Vector3d getEyePositionInterpolated(final Entity entity, final float partialTicks) {
        // Match the render/logical pose semantics used by the main chain so pick rays
        // start from the entity's eye in the same coordinate space as rendered sublevels.
        final SubLevel trackingSubLevel = this.getTrackingOrVehicleSubLevel(entity);

        if (trackingSubLevel instanceof ClientSubLevel) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) trackingSubLevel;
            final org.joml.Vector3d startPos = new org.joml.Vector3d(entity.xo, entity.yo + entity.getEyeHeight(), entity.zo);
            final org.joml.Vector3d endPos = new org.joml.Vector3d(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());

            final Pose3dc renderPose = clientSubLevel.renderPose(partialTicks);
            clientSubLevel.lastPose().transformPositionInverse(startPos);
            clientSubLevel.logicalPose().transformPositionInverse(endPos);

            startPos.lerp(endPos, partialTicks);
            renderPose.transformPosition(startPos);

            return startPos;
        } else {
            return JOMLConversion.toJOML(entity.getEyePosition(partialTicks));
        }
    }

    @Override
    public org.joml.Vector3dc getFeetPos(final Entity entity, final float partialTicks, final org.joml.Quaterniondc customOrientation) {
        // Get the entity's current position (local position if tracked by a sub-level)
        final org.joml.Vector3d pos = new org.joml.Vector3d(entity.getX(), entity.getY(), entity.getZ());

        // Get the tracking sub-level for the entity
        final SubLevel subLevel = this.getTrackingSubLevel(entity);

        if (subLevel != null) {
            // Get the pose (use LevelPoseProviderExtension if available, otherwise use logicalPose)
            final Pose3dc pose;
            final World level = entity.level;
            if (level instanceof LevelPoseProviderExtension) {
                final LevelPoseProviderExtension extension = (LevelPoseProviderExtension) level;
                pose = extension.sable$getPose(subLevel);
            } else {
                pose = subLevel.logicalPose();
            }
            // Transform the local position to global position
            pose.transformPosition(pos);
        }

        return pos;
    }

    @Override
    public @NotNull org.joml.Vector3d getFeetPos(final Entity entity, final float distanceDown) {
        final Quaterniondc orientation = EntitySubLevelUtil.getCustomEntityOrientation(entity, 1.0f);
        return new org.joml.Vector3d(this.getFeetPos(entity, distanceDown, orientation));
    }

    @Override
    public World getClientLevel() {
        // 1.16.5: client sub-levels are not ported; getContainingClient() expects
        // null here so it degrades to "no containing client sub-level" instead of throwing.
        return null;
    }
}