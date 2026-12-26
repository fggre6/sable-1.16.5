package dev.ryanhcode.sable.api;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.index.SableTags;
import dev.ryanhcode.sable.physics.impl.rapier.Rapier3D;
import dev.ryanhcode.sable.platform.SableAssemblyPlatform;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import dev.ryanhcode.sable.sublevel.tracking_points.TrackingPoint;
import dev.ryanhcode.sable.util.BoundedBitVolume3i;
import dev.ryanhcode.sable.util.LevelAccelerator;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.block.BellBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.HangingEntity;
import net.minecraft.inventory.IClearable;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.properties.BellAttachment;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tileentity.LockableLootTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.server.ServerWorld;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2i;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.*;

/**
 * Utility class for mass movement of collections of blocks between world and plot.
 */
public class SubLevelAssemblyHelper {

    /**
     * Simple Pair replacement for fastutil.Pair (not available in 1.16.5).
     */
    private static final class Pair<K, V> {
        private final K key;
        private final V value;

        private Pair(final K key, final V value) {
            this.key = key;
            this.value = value;
        }

        public static <K, V> Pair<K, V> of(final K key, final V value) {
            return new Pair<>(key, value);
        }

        public K key() {
            return this.key;
        }

        public V second() {
            return this.value;
        }

        @Override
        public boolean equals(final Object o) {
            if (this == o) return true;
            if (!(o instanceof Pair)) return false;
            final Pair<?, ?> pair = (Pair<?, ?>) o;
            return java.util.Objects.equals(this.key, pair.key) && java.util.Objects.equals(this.value, pair.value);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(this.key, this.value);
        }
    }

    /**
     * Assembles a collection of blocks into a sub-level.
     *
     * @param level  the level in which the blocks are located
     * @param anchor the block that will be placed at the center of the sub-level
     * @param blocks all blocks that will be assembled into the sub-level
     * @param bounds the bounds in which {@link TrackingPoint tracking points} and retained entities will be moved
     */
    public static ServerSubLevel assembleBlocks(final ServerWorld level, final BlockPos anchor, final Iterable<BlockPos> blocks, final BoundingBox3ic bounds) {
        final ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(level);
        assert container != null;

        final SubLevelPhysicsSystem physicsSystem = container.physicsSystem();
        final SubLevel containingSubLevel = (SubLevel) Sable.HELPER.getContaining(level, anchor.getX(), anchor.getZ());
        final Pose3d pose = new Pose3d();

        pose.position().set(anchor.getX() + 0.5, anchor.getY() + 0.5, anchor.getZ() + 0.5);
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("ASSEMBLE",
                "Step1 initial pose: anchor=(%d,%d,%d), pose.pos=(%.2f,%.2f,%.2f)",
                anchor.getX(), anchor.getY(), anchor.getZ(),
                pose.position().x(), pose.position().y(), pose.position().z());

        final Vector3d containingAngularVelocity = new Vector3d();
        final Vector3d containingLinearVelocity = new Vector3d();
        final Pose3d containingPose;

        if (containingSubLevel != null) {
            if (containingSubLevel.isRemoved()) {
                throw new RuntimeException("Sub-level assembly attempted inside plot of already removed sub-level");
            }

            containingPose = new Pose3d(containingSubLevel.logicalPose());

            containingPose.transformPosition(pose.position());
            pose.orientation().set(containingPose.orientation());

            final RigidBodyHandle containingHandle = physicsSystem.getPhysicsHandle((ServerSubLevel) containingSubLevel);

            containingHandle.getLinearVelocity(containingLinearVelocity);
            containingHandle.getAngularVelocity(containingAngularVelocity);
        } else {
            containingPose = null;
        }

        final ServerSubLevel subLevel = (ServerSubLevel) container.allocateNewSubLevel(pose);

        final LevelPlot plot = subLevel.getPlot();
        plot.newEmptyChunk(plot.getCenterChunk());

        final BlockPos plotAnchor = plot.getCenterBlock();
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("ASSEMBLE",
                "Step2 plot info: plotAnchor=(%d,%d,%d), plotPos=(%d,%d), centerChunk=(%d,%d), bounds=%s",
                plotAnchor.getX(), plotAnchor.getY(), plotAnchor.getZ(),
                plot.plotPos.x, plot.plotPos.z,
                plot.getCenterChunk().x, plot.getCenterChunk().z,
                plot.getBoundingBox().toString());
        final SubLevelAssemblyHelper.AssemblyTransform transform = new SubLevelAssemblyHelper.AssemblyTransform(anchor, plotAnchor, 0, Rotation.NONE, level);
        SubLevelAssemblyHelper.moveOtherStuff(level, transform, blocks, bounds);
        // Pass the target plot directly so moveBlocks writes to the correct chunks
        // (in 1.16.5 SubLevel shares the main ServerLevel, so plot chunks
        // are NOT accessible via level.getChunk() — only via PlotChunkHolder).
        SubLevelAssemblyHelper.moveBlocks(level, transform, blocks, plot);

        // Rebuild chunk bounding boxes so plot.getBoundingBox() returns the correct range.
        // moveBlocks writes blocks via chunk.setBlockState() which does NOT update
        // PlotChunkHolder.boundingBox. Without this, buildMassTracker() would iterate
        // over BoundingBox3i.EMPTY and find no solid blocks (centerOfMass = null).
        plot.rebuildAllChunkBoundingBoxes();

        // Rebuild mass tracker now that blocks have been moved into the plot.
        // In 1.21, MassTracker gets incremental updates during moveBlocks, but in 1.16.5
        // blocks are written via PlotChunkHolder (not the normal chunk system), so we
        // must explicitly rebuild after moveBlocks completes.
        subLevel.buildMassTracker();
        subLevel.updateMergedMassData(1.0f);
        final Vector3dc centerOfMass = subLevel.getMassTracker().getCenterOfMass();
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("ASSEMBLE",
                "Step3 mass tracker: centerOfMass=%s, plotBounds=%s",
                centerOfMass == null ? "NULL" : String.format("(%.2f,%.2f,%.2f)", centerOfMass.x(), centerOfMass.y(), centerOfMass.z()),
                plot.getBoundingBox().toString());

        final PhysicsPipeline pipeline = physicsSystem.getPipeline();

        if (centerOfMass == null) {
            // No solid blocks at all after moveBlocks.
            Sable.LOGGER.warn("Assembled sub-level {} has no solid blocks after moveBlocks. Removing it.", subLevel);
            container.removeSubLevel(subLevel, SubLevelRemovalReason.REMOVED);
            throw new IllegalStateException("Cannot assemble sub-level with no solid blocks (center of mass is null).");
        }

        // Update the physics body's mass properties now that centerOfMass is valid.
        // pipeline.add() was already called during onSubLevelAdded (body created at anchor position),
        // but with null centerOfMass. Now we refresh the stats so Rapier gets the correct mass data.
        pipeline.onStatsChanged(subLevel);

        net.minecraft.util.math.vector.Vector3d subLevelCenter = new net.minecraft.util.math.vector.Vector3d(anchor.getX(), anchor.getY(), anchor.getZ());

        subLevelCenter = subLevelCenter
                .subtract(new net.minecraft.util.math.vector.Vector3d(plotAnchor.getX(), plotAnchor.getY(), plotAnchor.getZ()))
                .add(centerOfMass.x(), centerOfMass.y(), centerOfMass.z());

        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("ASSEMBLE",
                "Step4 pose calc: anchor=(%d,%d,%d), plotAnchor=(%d,%d,%d), centerOfMass=%s, subLevelCenter=(%.2f,%.2f,%.2f)",
                anchor.getX(), anchor.getY(), anchor.getZ(),
                plotAnchor.getX(), plotAnchor.getY(), plotAnchor.getZ(),
                centerOfMass == null ? "NULL" : String.format("(%.2f,%.2f,%.2f)", centerOfMass.x(), centerOfMass.y(), centerOfMass.z()),
                subLevelCenter.x, subLevelCenter.y, subLevelCenter.z);

        subLevel.logicalPose().position().set(subLevelCenter.x, subLevelCenter.y, subLevelCenter.z);

        if (containingSubLevel != null) {
            kickFromContainingSubLevel(pipeline, subLevel, containingLinearVelocity, containingAngularVelocity, containingPose, !containingSubLevel.isRemoved() ? containingSubLevel : null);
        }

        if (!subLevel.isRemoved()) {
            pipeline.teleport(subLevel, subLevel.logicalPose().position(), subLevel.logicalPose().orientation());
        }

        subLevel.updateLastPose();

        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("ASSEMBLE",
                "Step5 final pose: logicalPose.pos=(%.2f,%.2f,%.2f), lastPose.pos=(%.2f,%.2f,%.2f), rotPt=(%.2f,%.2f,%.2f)",
                subLevel.logicalPose().position().x(), subLevel.logicalPose().position().y(), subLevel.logicalPose().position().z(),
                subLevel.lastPose().position().x(), subLevel.lastPose().position().y(), subLevel.lastPose().position().z(),
                subLevel.logicalPose().rotationPoint().x(), subLevel.logicalPose().rotationPoint().y(), subLevel.logicalPose().rotationPoint().z());

        SubLevelAssemblyHelper.moveTrackingPoints(level, bounds, subLevel, transform);

        return subLevel;
    }

    @ApiStatus.Internal
    public static void kickFromContainingSubLevel(final ServerWorld level,
                                                  final SubLevelPhysicsSystem physicsSystem,
                                                  final PhysicsPipeline pipeline,
                                                  final ServerSubLevel subLevel,
                                                  final SubLevel containingSubLevel) {

        final RigidBodyHandle containingHandle = physicsSystem.getPhysicsHandle((ServerSubLevel) containingSubLevel);
        final Vector3d linearVelocity = containingHandle.getLinearVelocity(new Vector3d());
        final Vector3d angularVelocity = containingHandle.getAngularVelocity(new Vector3d());
        final Pose3d containingPose = containingSubLevel.logicalPose();

        kickFromContainingSubLevel(pipeline, subLevel, linearVelocity, angularVelocity, containingPose, containingSubLevel);
    }

    @ApiStatus.Internal
    private static void kickFromContainingSubLevel(final PhysicsPipeline pipeline,
                                                   final ServerSubLevel subLevel,
                                                   final Vector3d containingLinearVelocity,
                                                   final Vector3d containingAngularVelocity,
                                                   final Pose3d containingPose,
                                                   @Nullable final SubLevel containingSubLevel) {
        final Pose3d originalPose = new Pose3d(subLevel.logicalPose());


        // re-transform after center of mass is fixed
        // we don't need to set the orientation again as it couldn't have changed
        containingPose.transformPosition(subLevel.logicalPose().position());

        final Vector3d localPos = subLevel.logicalPose().position().sub(containingPose.position(), new Vector3d());
        if (!subLevel.isRemoved()) {
            pipeline.addLinearAndAngularVelocity(subLevel, containingAngularVelocity.cross(localPos, localPos).add(containingLinearVelocity), containingAngularVelocity);
        }

        if (containingSubLevel != null) {
            subLevel.setSplitFrom((ServerSubLevel) containingSubLevel, originalPose);
        }
    }

    /**
     * Attempts to gather all connected blocks from a given assembly origin. <br/>
     * searches in a 3x3x3 area around every block
     *
     * @param gatherOrigin            Origin of the gathering process.
     * @param level                   The level this gathering is taking place in.
     * @param maximumBlocksToAssemble the maximum blocks to gather.
     * @param frontierPredicate       A specific predicate analysed per blockpos visited that is not an AIR block. Exposes the current BlockPos candidate and its blockstate.
     * @return a {@link GatherResult gather result} that holds the blocks gathered, bounds of the volume, and an error state if gathering was unsuccessful.
     */
    public static @NotNull SubLevelAssemblyHelper.GatherResult gatherConnectedBlocks(final BlockPos gatherOrigin, final ServerWorld level, final int maximumBlocksToAssemble, @Nullable final FrontierPredicate frontierPredicate) {
        final LinkedHashSet<Pair<BlockPos, BlockState>> frontier = new LinkedHashSet<>(1 << 12);
        final Set<BlockPos> blocks = new ObjectOpenHashSet<>(1 << 10);
        final LevelAccelerator accelerator = new LevelAccelerator(level);

        final BlockState gatherOriginState = accelerator.getBlockState(gatherOrigin);

        if (gatherOriginState.isAir()) {
            return new GatherResult(null, 0, null, GatherResult.State.NO_BLOCKS);
        }

        frontier.add(Pair.of(gatherOrigin, gatherOriginState));

        int minX = gatherOrigin.getX(), minY = gatherOrigin.getY(), minZ = gatherOrigin.getZ();
        int maxX = gatherOrigin.getX(), maxY = gatherOrigin.getY(), maxZ = gatherOrigin.getZ();


        int blockCount = 0;
        final BlockPos.Mutable mutablePos = new BlockPos.Mutable();
        while (!frontier.isEmpty()) {
            final Iterator<Pair<BlockPos, BlockState>> it = frontier.iterator();
            final Pair<BlockPos, BlockState> pair = it.next();
            it.remove();
            final BlockPos pos = pair.key();

            blockCount++;
            if (blockCount > maximumBlocksToAssemble) {
                return new GatherResult(null, blockCount, null, GatherResult.State.TOO_MANY_BLOCKS);
            }

            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());

            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());

            blocks.add(pos);

            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        if (x == 0 && y == 0 && z == 0) {
                            continue;
                        }

                        // don't connect corners, only edges
                        final int absTotal = Math.abs(x) + Math.abs(y) + Math.abs(z);
                        if (absTotal == 3) {
                            continue;
                        }

                        final BlockPos candidate = mutablePos.set(pos.getX() + x, pos.getY() + y, pos.getZ() + z);

                        if (frontier.contains(candidate)) {
                            continue;
                        }

                        final Direction direction = absTotal == 1 ? Direction.getNearest(x, y, z) : null;
                        final BlockState candidateState = accelerator.getBlockState(candidate);

                        if (candidateState.isAir()) {
                            continue;
                        }

                        if (frontierPredicate != null && !frontierPredicate.isValidConnection(pos, pair.second(), candidate, candidateState, direction)) {
                            continue;
                        }

                        if (!blocks.contains(candidate)) {
                            frontier.add(Pair.of(candidate.immutable(), candidateState));
                        }
                    }
                }
            }
        }

        final BoundingBox3i bounds = new BoundingBox3i(
                minX, minY, minZ,
                maxX, maxY, maxZ
        );

        if (blocks.isEmpty()) {
            return new GatherResult(null, blockCount, null, GatherResult.State.NO_BLOCKS);
        }

        return new GatherResult(blocks, blockCount, bounds, GatherResult.State.SUCCESS);
    }

    public static void moveTrackingPoints(final ServerWorld level, final BoundingBox3ic bounds, final ServerSubLevel subLevel, final AssemblyTransform transform) {
        final SubLevelTrackingPointSavedData data = SubLevelTrackingPointSavedData.getOrLoad(level);
        // 1.16.5: getAllTrackingPoints() doesn't take bounds parameter; filter manually
        final Iterable<Map.Entry<UUID, TrackingPoint>> points = data.getAllTrackingPoints();

        for (final Map.Entry<UUID, TrackingPoint> entry : points) {
            final UUID key = entry.getKey();
            final TrackingPoint oldPoint = entry.getValue();
            // Only move tracking points within the bounds
            if (!bounds.contains(oldPoint.point())) {
                continue;
            }
            final TrackingPoint point = new TrackingPoint(
                    subLevel != null,
                    subLevel != null ? subLevel.getUniqueId() : null,
                    subLevel != null ? subLevel.getLastSerializationPointer() : null,
                    JOMLConversion.toJOML(transform.apply(JOMLConversion.toMojang(oldPoint.point()))),
                    oldPoint.globalPlaceholderPosition()
            );

            data.setTrackingPoint(key, point);
        }
    }

    public static void moveOtherStuff(final ServerWorld level, final AssemblyTransform transform, final Iterable<BlockPos> blocks, final BoundingBox3ic bounds) {
        final List<Entity> entities = level.getEntitiesOfClass(Entity.class, bounds.toAABB().inflate(2.0));
        final boolean needsBitSet = needsBitSet(level, bounds, entities);

        if (!needsBitSet) return;

        final BoundedBitVolume3i volume = BoundedBitVolume3i.fromBlocks(blocks);
        assert volume != null;

        for (final Entity entity : entities) {
            boolean moveEntity = false;

            if (entity instanceof HangingEntity) {
                final HangingEntity hangingEntity = (HangingEntity) entity;
                final AxisAlignedBB box = hangingEntity.getBoundingBox();
                for (final BlockPos blockPos : BlockPos.betweenClosed(
                        new BlockPos(box.minX, box.minY, box.minZ),
                        new BlockPos(box.maxX, box.maxY, box.maxZ))) {
                    if (volume.getOccupied(blockPos.getX(), blockPos.getY(), blockPos.getZ())) {
                        moveEntity = true;
                        break;
                    }
                }
            }

            if (moveEntity) {
                final net.minecraft.util.math.vector.Vector3d newPos = transform.apply(entity.position());
                entity.setPos(newPos.x, newPos.y, newPos.z);
            }
        }
    }

    private static boolean needsBitSet(final ServerWorld level, final BoundingBox3ic bounds, final List<Entity> entities) {
        return !entities.isEmpty();
    }

    /**
     * For what good is the movement of a king if his people do not follow?
     *
     * @param level      the source level where blocks currently exist
     * @param transform  the coordinate transform from source to destination
     * @param blocks     the blocks to move
     * @param targetPlot the plot of the destination sub-level to write blocks into.
     *                   May be null if moving within the same level (not into a sub-level plot).
     *                   In 1.16.5 this is REQUIRED because SubLevel shares the main ServerLevel
     *                   — without it, resultingLevel.getChunk() would return the main world's chunk
     *                   and blocks would be written to the wrong place.
     */
    public static void moveBlocks(final ServerWorld level, final AssemblyTransform transform, final Iterable<BlockPos> blocks, final @Nullable LevelPlot targetPlot) {
        final ServerWorld resultingLevel = transform.resultingLevel;

        final LevelAccelerator accelerator = new LevelAccelerator(level);
        final BlockState airState = Blocks.AIR.defaultBlockState();

        final List<BlockState> states = new ArrayList<>();

        BlockPos firstBlock = null;
        Vector2i chunkBoundsMin = null;
        Vector2i chunkBoundsMax = null;
        for (final BlockPos block : blocks) {
            if (firstBlock == null) {
                firstBlock = block;
            }
            final ChunkPos chunk = new ChunkPos(transform.apply(block));

            final Vector2i jomlChunkPos = new Vector2i(chunk.x, chunk.z);
            if (chunkBoundsMin == null) {
                chunkBoundsMin = new Vector2i(jomlChunkPos);
                chunkBoundsMax = new Vector2i(jomlChunkPos);
            }

            chunkBoundsMin.min(jomlChunkPos);
            chunkBoundsMax.max(jomlChunkPos);
        }

        // Ensure the plot has chunks for all destination coordinates.
        // NOTE: We do NOT use Sable.HELPER.getContaining() here because the default companion
        // implementation returns null (no chunk tracking is wired up yet in 1.16.5 port).
        // The caller already knows the target plot, so we use it directly.
        if (targetPlot != null) {
            for (int chunkX = chunkBoundsMin.x; chunkX <= chunkBoundsMax.x; chunkX++) {
                for (int chunkZ = chunkBoundsMin.y; chunkZ <= chunkBoundsMax.y; chunkZ++) {
                    if (targetPlot.getChunkHolder(targetPlot.toLocal(new ChunkPos(chunkX, chunkZ))) == null) {
                        targetPlot.newEmptyChunk(new ChunkPos(chunkX, chunkZ));
                    }
                }
            }
        }

        // In 1.16.5, SubLevel does not have its own ServerLevel; it shares the main ServerLevel.
        // Therefore resultingLevel.getChunk() returns the main world's chunk, NOT the plot's chunk.
        // We must resolve the correct chunk from the plot's PlotChunkHolder when writing blocks.
        final java.util.function.Function<BlockPos, Chunk> chunkResolver;
        if (targetPlot != null) {
            chunkResolver = (pos) -> {
                final ChunkPos cp = new ChunkPos(pos);
                final PlotChunkHolder holder = targetPlot.getChunkHolder(targetPlot.toLocal(cp));
                if (holder != null) {
                    return holder.getChunk();
                }
                // Fallback: if no plot chunk holder exists, get from the level
                return level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            };
        } else {
            final LevelAccelerator resultingAccelerator = new LevelAccelerator(resultingLevel);
            chunkResolver = (pos) -> resultingAccelerator.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        }

        SableAssemblyPlatform.INSTANCE.setIgnoreOnPlace(resultingLevel, true);
        for (final BlockPos block : blocks) {
            final BlockState state = accelerator.getBlockState(block);
            final BlockPos newPos = transform.apply(block);

            try {
                final BlockState subLevelState = transform.apply(state);

                if (state.getBlock() instanceof BlockSubLevelAssemblyListener) {
                    final BlockSubLevelAssemblyListener listener = (BlockSubLevelAssemblyListener) state.getBlock();
                    listener.beforeMove(level, resultingLevel, state, block, newPos);
                }

                final TileEntity blockEntity = level.getBlockEntity(block);

                CompoundNBT tag = null;

                if (blockEntity != null) {
                    tag = blockEntity.save(new CompoundNBT());

                    tag.putInt("x", newPos.getX());
                    tag.putInt("y", newPos.getY());
                    tag.putInt("z", newPos.getZ());
                }

                if (state.is(SableTags.SILENT_ASSEMBLY_REMOVAL)) {
                    level.removeBlockEntity(block);
                } else {
                    // This is the "correct" way to remove a block from the world, but many mods do not implement
                    // Clearable correctly. The above tag exists to allow this issue to be "fixed" on a case-by-case
                    // basis without updating a mod's code
                    //
                    // A real solution is to implement Clearable on all block entities that can be cleared in the
                    // same way as Vanilla MC. See SetBlockCommand
                    if (blockEntity instanceof LockableLootTileEntity) {
                        final LockableLootTileEntity container = (LockableLootTileEntity) blockEntity;
                        container.setLootTable(null, 0L);
                    }
                    IClearable.tryClear(blockEntity);
                }

                final Chunk chunk = chunkResolver.apply(newPos);

                chunk.setBlockState(newPos, subLevelState, true);
                states.add(subLevelState);

                // Get block entity from the same chunk we just wrote to (the plot's chunk),
                // not from resultingLevel which would look in the main world's chunk system.
                final TileEntity newBlockEntity = chunk.getBlockEntity(newPos);

                if (newBlockEntity != null && tag != null) {
                    newBlockEntity.load(subLevelState, tag);
                }

                if (state.getBlock() instanceof BlockSubLevelAssemblyListener) {
                    final BlockSubLevelAssemblyListener listener = (BlockSubLevelAssemblyListener) state.getBlock();
                    listener.afterMove(level, resultingLevel, state, block, newPos);
                }

                level.onBlockStateChange(newPos, airState, state);
            } catch (final Exception e) {
                Sable.LOGGER.error("Failed to move block {} at {} to {}", state, block, newPos, e);
            }
        }
        SableAssemblyPlatform.INSTANCE.setIgnoreOnPlace(resultingLevel, false);

        int i = 0;
        for (final BlockPos untransformed : blocks) {
            final BlockPos pos = transform.apply(untransformed);

            try {
                final Chunk levelchunk = chunkResolver.apply(pos);
                final BlockState subLevelState = states.get(i);
                SubLevelAssemblyHelper.markAndNotifyBlock(resultingLevel, pos, levelchunk, airState, subLevelState, 3, 512);
            } catch (final Exception e) {
                Sable.LOGGER.error("Failed to mark & notify block {} (untransformed = {})", pos, untransformed, e);
            }

            i++;
        }

        SableAssemblyPlatform.INSTANCE.setIgnoreOnPlace(resultingLevel, true);
        // destroy all the old blocks
        for (final BlockPos block : blocks) {
            try {
                final Chunk chunk = accelerator.getChunk(block.getX() >> 4,
                        block.getZ() >> 4);

                level.onBlockStateChange(block, chunk.getBlockState(block), airState);
                chunk.setBlockState(block, airState, true);
            } catch (final Exception e) {
                Sable.LOGGER.error("Failed to destroy old block during assembly {}", block, e);
            }
        }
        SableAssemblyPlatform.INSTANCE.setIgnoreOnPlace(resultingLevel, false);

        for (final BlockPos block : blocks) {
            final BlockState subLevelState = airState;
            resultingLevel.sendBlockUpdated(block, Blocks.STONE.defaultBlockState(), subLevelState, 3);
        }
    }

    public static void markAndNotifyBlock(final World level, final BlockPos pPos, @Nullable final Chunk levelchunk, final BlockState oldState, final BlockState newState, final int pFlags, final int pRecursionLeft) {
        final Block block = newState.getBlock();
        final BlockState worldState = level.getBlockState(pPos);
        if (worldState == newState) {
            if (oldState != worldState) {
                // setBlocksDirty does not exist in 1.16.5, skipping
            }

            if ((pFlags & 2) != 0) {
                level.sendBlockUpdated(pPos, oldState, newState, pFlags);
            }

            if ((pFlags & 1) != 0) {
                level.neighborChanged(pPos, oldState.getBlock(), pPos);
                if (newState.hasAnalogOutputSignal()) {
                    level.updateNeighbourForOutputSignal(pPos, block);
                }
            }

            if ((pFlags & 16) == 0 && pRecursionLeft > 0) {
                final int i = pFlags & -34;
                oldState.updateIndirectNeighbourShapes(level, pPos, i, pRecursionLeft - 1);
                newState.updateNeighbourShapes(level, pPos, i, pRecursionLeft - 1);
                newState.updateIndirectNeighbourShapes(level, pPos, i, pRecursionLeft - 1);
            }

            level.onBlockStateChange(pPos, oldState, worldState);
        }
    }

    @FunctionalInterface
    public interface FrontierPredicate {

        /**
         * @param originPos     the pos that is attempting to connect to `pos`
         * @param originState   the state that is attempting to connect to `pos`
         * @param pos           the block we are trying to connect to
         * @param state         the state of the block we are trying to connect to
         * @param directionFrom the direction we are checking connection from, or null if the connection is along diagonals
         * @return if the connection is valid
         */
        boolean isValidConnection(BlockPos originPos, BlockState originState, BlockPos pos, BlockState state, @Nullable Direction directionFrom);

    }

    /**
     * Transform for assembly/dissasembly
     */
    public static class AssemblyTransform {

        private final BlockPos anchorPos;
        private final BlockPos resultingAnchorPos;

        /**
         * 90-degree counter clockwise increments
         */
        private final int angle;
        private final Rotation rotation;

        private final ServerWorld resultingLevel;

        public AssemblyTransform(final BlockPos anchorPos,
                                 final BlockPos resultingAnchorPos,
                                 final int angle,
                                 final Rotation rotation,
                                 final ServerWorld resultingLevel) {
            this.anchorPos = anchorPos;
            this.resultingAnchorPos = resultingAnchorPos;
            this.angle = angle;
            this.rotation = rotation;
            this.resultingLevel = resultingLevel;
        }

        public net.minecraft.util.math.vector.Vector3d apply(net.minecraft.util.math.vector.Vector3d pos) {
            pos = pos.subtract(new net.minecraft.util.math.vector.Vector3d(this.anchorPos.getX() + 0.5, this.anchorPos.getY() + 0.5, this.anchorPos.getZ() + 0.5))
                    .yRot((float) (this.angle * Math.PI / 2.0))
                    .add(new net.minecraft.util.math.vector.Vector3d(this.resultingAnchorPos.getX() + 0.5, this.resultingAnchorPos.getY() + 0.5, this.resultingAnchorPos.getZ() + 0.5));
            return pos;
        }

        public BlockPos apply(final BlockPos pos) {
            return new BlockPos(this.apply(new net.minecraft.util.math.vector.Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)));
        }

        public BlockState apply(BlockState state) {
            final Block block = state.getBlock();

            if (block instanceof BellBlock) {
                if (state.getValue(BlockStateProperties.BELL_ATTACHMENT) == BellAttachment.DOUBLE_WALL)
                    state = state.setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachment.SINGLE_WALL);
                return state.setValue(BellBlock.FACING,
                        this.rotation.rotate(state.getValue(BellBlock.FACING)));
            }

            return state.rotate(this.rotation);
        }

        public ServerWorld getLevel() {
            return this.resultingLevel;
        }

        public Rotation getRotation() {
            return this.rotation;
        }
    }

    /**
     * The result of {@link SubLevelAssemblyHelper#gatherConnectedBlocks(BlockPos, ServerWorld, int, FrontierPredicate)}  gather connected blocks}.
     *
     * @param blocks        The blocks gathered during the process.
     * @param boundingBox   The total bounding box for this gathering
     * @param checkedBlocks How many blocks were checked in the process.
     * @param assemblyState The error state of this process.
     */
    public static class GatherResult {
        @Nullable
        private final Set<BlockPos> blocks;
        private final int checkedBlocks;
        @Nullable
        private final BoundingBox3i boundingBox;
        private final State assemblyState;

        public GatherResult(@Nullable final Set<BlockPos> blocks, final int checkedBlocks, @Nullable final BoundingBox3i boundingBox,
                            final State assemblyState) {
            this.blocks = blocks;
            this.checkedBlocks = checkedBlocks;
            this.boundingBox = boundingBox;
            this.assemblyState = assemblyState;
        }

        @Nullable
        public Set<BlockPos> blocks() {
            return this.blocks;
        }

        public int checkedBlocks() {
            return this.checkedBlocks;
        }

        @Nullable
        public BoundingBox3i boundingBox() {
            return this.boundingBox;
        }

        public State assemblyState() {
            return this.assemblyState;
        }

        public enum State {
            SUCCESS("commands.sable.sub_level.assemble.connected.success"),
            TOO_MANY_BLOCKS("commands.sable.sub_level.assemble.connected.too_many_blocks"),
            NO_BLOCKS("commands.sable.sub_level.assemble.no_blocks");

            public final String errorKey;

            State(final String errorKey) {
                this.errorKey = errorKey;
            }
        }
    }
}
