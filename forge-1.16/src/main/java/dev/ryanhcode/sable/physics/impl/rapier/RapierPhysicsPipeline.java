package dev.ryanhcode.sable.physics.impl.rapier;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockWithSubLevelCollisionCallback;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.*;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.physics.object.box.BoxHandle;
import dev.ryanhcode.sable.api.physics.object.box.BoxPhysicsObject;
import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
// import dev.ryanhcode.sable.api.sublevel.KinematicContraption;  // 暂时排除
import dev.ryanhcode.sable.companion.math.*;
import dev.ryanhcode.sable.physics.chunk.VoxelNeighborhoodState;
import dev.ryanhcode.sable.physics.config.PhysicsConfigData;
import dev.ryanhcode.sable.physics.impl.rapier.box.RapierBoxHandle;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderBakery;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderData;
import dev.ryanhcode.sable.physics.impl.rapier.constraint.fixed.RapierFixedConstraintHandle;
import dev.ryanhcode.sable.physics.impl.rapier.constraint.free.RapierFreeConstraintHandle;
import dev.ryanhcode.sable.physics.impl.rapier.constraint.generic.RapierGenericConstraintHandle;
import dev.ryanhcode.sable.physics.impl.rapier.constraint.rotary.RapierRotaryConstraintHandle;
import dev.ryanhcode.sable.physics.impl.rapier.rope.RapierRopeHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.util.LevelAccelerator;
import dev.ryanhcode.sable.util.SableMathUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceList;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SoundType;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.crash.ReportedException;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.server.ServerWorld;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Implementation of {@link PhysicsPipeline} for the rust Rapier 3D physics engine.
 */
public class RapierPhysicsPipeline implements PhysicsPipeline {

    /**
     * Distance threshold for uploading sub-contraptions to the physics pipeline
     */
    private static final double DISTANCE_THRESHOLD = 1e-7;

    /**
     * Angle threshold for uploading sub-contraptions to the physics pipeline
     */
    private static final double ANGULAR_THRESHOLD = 1e-7;

    private final ServerWorld level;
    private final LevelAccelerator accelerator;
    private int sable$octreeDiagCount = 0;
    // 1.16.5: track plot sections already uploaded into a sub-level rigid body's octree so
    // handleBlockChange can lazily initialize them (Rapier changeBlock is a no-op unless the
    // section exists in main_level_chunks).
    private final it.unimi.dsi.fastutil.longs.LongOpenHashSet uploadedPlotSections = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
    private final RapierVoxelColliderBakery colliderBakery;
    private final Int2ObjectMap<ServerSubLevel> activeSubLevels = new Int2ObjectArrayMap<>();
    // private final Object2ObjectMap<KinematicContraption, TrackedKinematicContraption> activeContraptions = new Object2ObjectOpenHashMap<>();  // 暂时排除
    private final Long2LongOpenHashMap recentCollisions = new Long2LongOpenHashMap();
    private final ReferenceList<PhysicsPipelineBody> queuedWakeUps = new ReferenceArrayList<>();
    private final double[] poseCache;
    private RapierPhysicsScene scene;

    public RapierPhysicsPipeline(final ServerWorld level) {
        this.level = level;
        this.accelerator = new LevelAccelerator(level);
        this.colliderBakery = new RapierVoxelColliderBakery(this.accelerator);
        this.recentCollisions.defaultReturnValue(-1);
        this.poseCache = new double[7];
    }

    /**
     * Packs a voxel collider ID and neighborhood state into an integer the rapier companion library will re-interpret as a block-state.
     * @return the packed block state
     */
    private static int packBlockState(final VoxelNeighborhoodState state, final int colliderID) {
        return ((int) state.byteRepresentation()) | (colliderID << 16);
    }

    protected long getSceneHandle() {
        if (this.scene == null) {
            throw new IllegalStateException("Physics scene is not initialized");
        }
        return this.scene.handle();
    }

    /**
     * Initializes the physics pipeline.
     *
     * @param gravity the gravity vector
     * @param universalDrag the universal drag to apply to all bodies
     */
    @Override
    public void init(@Nullable final Vector3dc gravity, final double universalDrag) {
        try {
            this.scene = new RapierPhysicsScene(Rapier3D.initialize(gravity.x(), gravity.y(), gravity.z(), universalDrag));
        } catch (final UnsatisfiedLinkError e) {
            Sable.LOGGER.error("Sable has failed to link with the natives for its Rapier pipeline. Please report with system details to " + Sable.ISSUE_TRACKER_URL, e);
            final CrashReport crashReport = CrashReport.forThrowable(e.getCause(), "Sable linking with Rapier natives");
            final CrashReportCategory category = crashReport.addCategory("Natives");
            category.setDetail("Name", Rapier3D.NATIVE_NAME);
            throw new ReportedException(crashReport);
        }
    }

    /**
     * Disposes all resources used by the physics pipeline.
     */
    @Override
    public void dispose() {
        if (this.scene != null) {
            Rapier3D.dispose(this.scene.handle());
            this.scene = null;
        }
    }

    /**
     * Runs a physics tick with a time step of {@code 1.0 / 20.0} seconds.
     */
    @Override
    public void prePhysicsTicks() {
        final double timeStep = 1.0 / 20.0;
        Rapier3D.tick(this.scene.handle(), timeStep);
    }

    /**
     * Runs a physics substep with a time step of {@code 1.0 / 20.0 / substeps} seconds.
     *
     * @param timeStep the time step of this physics substep [s]
     */
    @Override
    public void physicsTick(final double timeStep) {
        // this.updateContraptionPoses();  // TEMPORARILY DISABLED - KinematicContraption excluded from build
        Rapier3D.step(this.scene.handle(), timeStep);

        for (final PhysicsPipelineBody queuedWakeUp : this.queuedWakeUps) {
            if (queuedWakeUp.isRemoved()) {
                continue;
            }
            if (!this.contains(queuedWakeUp)) {
                continue;
            }

            Rapier3D.wakeUpObject(this.scene.handle(), queuedWakeUp.getRuntimeId());
        }

        this.queuedWakeUps.clear();
    }

    /**
     * Called after all physics substeps have been run, to finalize the physics tick.
     */
    @Override
    public void postPhysicsTicks() {
        this.processCollisionEffects();
    }

    /**
     * Runs a tick to update any separate sub-level tracking / logic, even if physics is currently paused
     */
    @Override
    public void tick() {
        this.accelerator.clearCache();
    }

    /**
     * Adds a {@link SubLevel} to the physics pipeline.
     */
    @Override
    public void add(final ServerSubLevel subLevel, final Pose3dc pose) {
        this.assertBodyValid(subLevel);

        final Vector3dc pos = pose.position();
        final Quaterniondc rot = pose.orientation();

        final int id = Rapier3D.getID(subLevel);
        Rapier3D.createSubLevel(this.scene.handle(), id, new double[]{pos.x(), pos.y(), pos.z(), rot.x(), rot.y(), rot.z(), rot.w()});

        subLevel.updateMergedMassData(1.0f);
        final Vector3dc centerOfMass = subLevel.getMassTracker().getCenterOfMass();

        if (centerOfMass != null) {
            subLevel.logicalPose().rotationPoint().set(centerOfMass);
            this.activeSubLevels.put(id, subLevel);
            this.onStatsChanged(subLevel);
        } else {
            // centerOfMass is null (plot still empty) - add to activeSubLevels
            // so that later onStatsChanged() can update the center of mass.
            // Rotation point will be set when centerOfMass becomes available.
            this.activeSubLevels.put(id, subLevel);
        }
    }

    /**
     * Removes a {@link SubLevel} from the physics pipeline.
     * Safe to call even if the sub-level was never added (e.g. onSubLevelAdded rejected it).
     */
    @Override
    public void remove(final ServerSubLevel subLevel) {
        final int id = Rapier3D.getID(subLevel);
        // Critical: only call native remove if the sub-level was actually added.
        // If we remove a non-existent rigid body ID, Rapier will panic and abort the JVM.
        if (this.activeSubLevels.remove(id) != null) {
            Rapier3D.removeSubLevel(this.scene.handle(), id);
        }
    }

    /**
     * @return true if the given sub-level has an active rigid body in this pipeline.
     */
    public boolean contains(final ServerSubLevel subLevel) {
        return this.activeSubLevels.containsKey(Rapier3D.getID(subLevel));
    }

    @Override
    public boolean contains(final PhysicsPipelineBody body) {
        return body instanceof ServerSubLevel && this.contains((ServerSubLevel) body);
    }

    /**
     * Adds a kinematic contraption to the scene
     * TEMPORARILY DISABLED - KinematicContraption excluded from build
     */
    /*
    @Override
    public void add(final KinematicContraption contraption) {
        if (this.activeContraptions.containsKey(contraption)) {
            throw new IllegalStateException("Contraption " + contraption + " is already present in pipeline");
        }

        final int id = this.getNextRuntimeID();
        this.activeContraptions.put(contraption, new TrackedKinematicContraption(new Vector3d(), new Quaterniond(), new Vector3d(), new Vector3d(), id));

        final SubLevel mountSubLevel = Sable.HELPER.getContaining(this.level, contraption.sable$getPosition());
        final int mountId = mountSubLevel != null ? Rapier3D.getID((ServerSubLevel) mountSubLevel) : -1;

        final BoundingBox3i localBounds = new BoundingBox3i();
        contraption.sable$getLocalBounds(localBounds);

        final Vector3dc pos = contraption.sable$getPosition();
        final Quaterniond rot = contraption.sable$getOrientation();
        final double[] pose = {pos.x(), pos.y(), pos.z(), rot.x(), rot.y(), rot.z(), rot.w()};

        Rapier3D.createKinematicContraption(this.scene.handle(), mountId, id, pose);

        // collect chunks - Java 8 compatible inner class instead of record
        final class UploadingContraptionChunk {
            private final int[] data;

            UploadingContraptionChunk(int[] data) {
                this.data = data;
            }

            int[] data() {
                return data;
            }
        }
        final Long2ObjectMap<UploadingContraptionChunk> chunks = new Long2ObjectOpenHashMap<>();

        final BlockPos.Mutable blockPos = new BlockPos.Mutable();
        for (int x = localBounds.minX(); x <= localBounds.maxX(); x++) {
            for (int z = localBounds.minZ(); z <= localBounds.maxZ(); z++) {
                for (int y = localBounds.minY(); y <= localBounds.maxY(); y++) {
                    final BlockState blockState = contraption.sable$blockGetter().getBlockState(blockPos.setPos(x, y, z));

                    if (blockState.isAir()) continue;

                    final SectionPos sectionPos = SectionPos.of(blockPos);
                    final UploadingContraptionChunk chunk = chunks.computeIfAbsent(sectionPos.asLong(), longPos -> new UploadingContraptionChunk(new int[4096]));

                    final VoxelNeighborhoodState state = VoxelNeighborhoodState.CORNER;
                    final RapierVoxelColliderData colliderData = this.colliderBakery.getPhysicsDataForBlock(blockState);

                    final int index = (x & 15) + ((z & 15) << 4) + ((y & 15) << 8);

                    final int colliderValue = colliderData == null ? 0 : colliderData.handle() + 1;
                    chunk.data[index] = packBlockState(state, colliderValue);
                }
            }
        }

        if (contraption.sable$shouldCollide()) {
            for (final Long2ObjectMap.Entry<UploadingContraptionChunk> entry : chunks.long2ObjectEntrySet()) {
                final SectionPos sectionPos = SectionPos.of(entry.getLongKey());
                final UploadingContraptionChunk chunk = entry.getValue();
                Rapier3D.addKinematicContraptionChunkSection(this.scene.handle(), id, sectionPos.x(), sectionPos.y(), sectionPos.z(), chunk.data());
            }
        }

        this.updateContraptionPose(contraption, 1.0f);
        Rapier3D.setLocalBounds(this.scene.handle(), id, localBounds.minX, localBounds.minY, localBounds.minZ, localBounds.maxX, localBounds.maxY, localBounds.maxZ);
    }
    */

    /**
     * Removes a kinematic contraption from the scene
     * TEMPORARILY DISABLED - KinematicContraption excluded from build
     */
    /*
    @Override
    public void remove(final KinematicContraption contraption) {
        final TrackedKinematicContraption removed = this.activeContraptions.remove(contraption);

        if (removed == null) {
            return;
        }

        Rapier3D.removeKinematicContraption(this.scene.handle(), removed.id());
    }
    */

    /**
     * Queries the physics pipeline for the current pose of a {@link SubLevel}.
     */
    @Override
    public Pose3d readPose(final PhysicsPipelineBody body, final Pose3d dest) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return dest;
        }
        Rapier3D.getPose(this.scene.handle(), Rapier3D.getID(body), this.poseCache);

        dest.position().set(this.poseCache[0], this.poseCache[1], this.poseCache[2]);
        dest.orientation().set(this.poseCache[3], this.poseCache[4], this.poseCache[5], this.poseCache[6]);

        return dest;
    }

    /**
     * Adds a rope to the physics pipeline
     */
    @Override
    public RopeHandle addRope(final RopePhysicsObject rope) {
        return RapierRopeHandle.create(this.scene.handle(), rope.getCollisionRadius(), rope.getPoints());
    }

    /**
     * Adds a box to the physics pipeline
     */
    @Override
    public BoxHandle addBox(final BoxPhysicsObject box) {
        return RapierBoxHandle.create(this.scene.handle(), box.getPose(), box.getHalfExtents(), box.getMass());
    }

    /**
     * Handles the addition of a chunk section to the physics context
     */
    @Override
    public void handleChunkSectionAddition(final ChunkSection section, final int x, final int y, final int z, final boolean uploadDataIfGlobal) {
        this.accelerator.clearCache();

        // this means the x coordinate is the fastest changing, then z, then y
        final int[] array = new int[4096];

        final SectionPos sectionPos = SectionPos.of(x, y, z);

        // 1.16.5: resolve the plot BEFORE reading blocks. For plot sections the real chunk
        // lives in the plot's chunks[] array at a far-away global coordinate; calling
        // accelerator.getChunk(x, z) would load a main-world chunk (all air) instead.
        final LevelPlot plot = SubLevelContainer.getContainer(this.level).getPlot(x, z);
        final boolean global = plot == null;

        // if it's only air, all zeros will do. it'll default to empty neighborhood state and 0 (empty) collider ID
        if (!section.isEmpty()) {
            final Chunk chunk = plot != null
                    ? plot.getChunk(plot.toLocal(new net.minecraft.util.math.ChunkPos(x, z)))
                    : this.accelerator.getChunk(x, z);

            for (int bx = 0; bx < 16; bx++) {
                for (int bz = 0; bz < 16; bz++) {
                    for (int by = 0; by < 16; by++) {
                        final BlockPos globalPos = new BlockPos(bx + (sectionPos.x() << 4), by + (sectionPos.y() << 4), bz + (sectionPos.z() << 4));
                        final VoxelNeighborhoodState state = VoxelNeighborhoodState.getState(this.accelerator, globalPos, chunk);
                        final RapierVoxelColliderData colliderData = this.colliderBakery.getPhysicsDataForBlock(this.accelerator.getBlockState(chunk, globalPos));

                        final int index = bx + (bz << 4) + (by << 8);

                        final int colliderValue = colliderData == null ? 0 : colliderData.handle() + 1;
                        array[index] = packBlockState(state, colliderValue);
                    }
                }
            }
        }

        int id = -1;

        if (plot != null && uploadDataIfGlobal) {
            final ServerSubLevel subLevel = (ServerSubLevel) plot.getSubLevel();
            if (this.contains(subLevel)) {
                id = Rapier3D.getID(subLevel);
                this.uploadedPlotSections.add(SectionPos.asLong(x, y, z));
            }
        }
        if (sable$octreeDiagCount < 12) {
            sable$octreeDiagCount++;
            int nonEmpty = 0;
            int withCollider = 0;
            for (int v : array) {
                if ((v & 0xFFFF) != 0) nonEmpty++;
                if ((v >>> 16) != 0) withCollider++;
            }
            Sable.LOGGER.info("[SABLE-OCTREE] global={} id={} section=({},{},{}) nonEmptyState={} withCollider={} uploadedIfGlobal={}",
                    global, id, x, y, z, nonEmpty, withCollider, uploadDataIfGlobal);
        }
        Rapier3D.addChunk(this.scene.handle(), x, y, z, array, global, id);
    }

    /**
     * Handles the removal of a chunk section from the physics context
     */
    @Override
    public void handleChunkSectionRemoval(final int x, final int y, final int z) {
        Rapier3D.removeChunk(this.scene.handle(), x, y, z, !SubLevelContainer.getContainer(this.level).inBounds(x, z));
    }

    /**
     * Handles the change of a block (from oldState to newState) in a chunk at chunk-relative position x, y, z.
     * Only called server-side.
     *
     * @param x chunk-relative x position
     * @param y chunk-relative y position
     * @param z chunk-relative z position
     */
    @Override
    public void handleBlockChange(final SectionPos sectionPos, final ChunkSection chunk, int x, int y, int z, final BlockState oldState, final BlockState newState) {
        // 1.16.5: lazily initialize the sub-level rigid body's octree section on first block
        // change. In 1.21 the ticket system uploads plot sections via ServerLevelPlot.addChunkHolder;
        // 1.16.5 has no ticket system, so without this the plot section is absent from
        // main_level_chunks and Rapier's changeBlock is a no-op -> the sub-level body has an
        // empty octree and falls straight through the main-world ground.
        final long sectionKey = SectionPos.asLong(sectionPos.x(), sectionPos.y(), sectionPos.z());
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        // 1.16.5: plot blocks live at far-away global coordinates inside the plot's own chunks,
        // so block states/neighbours must be read from the plot (main world there is always air).
        final LevelPlot plot = container != null ? container.getPlot(sectionPos.x(), sectionPos.z()) : null;
        if (plot != null && !this.uploadedPlotSections.contains(sectionKey)) {
            this.handleChunkSectionAddition(chunk, sectionPos.x(), sectionPos.y(), sectionPos.z(), true);
        }

        x = (sectionPos.x() << 4) + x;
        y = (sectionPos.y() << 4) + y;
        z = (sectionPos.z() << 4) + z;

        final BlockPos globalBlockPos = new BlockPos(x, y, z);

        if (plot != null) {
            for (final Direction dir : Direction.values()) {
                final BlockPos pos = new BlockPos(globalBlockPos.getX() + dir.getStepX(), globalBlockPos.getY() + dir.getStepY(), globalBlockPos.getZ() + dir.getStepZ());
                // 越界/未加载的 plot 邻居在 Rapier 端没有对应 section，changeBlock 也会是 no-op，直接跳过
                final Chunk neighborChunk = this.getPlotChunk(plot, pos);
                if (neighborChunk == null) {
                    continue;
                }
                final VoxelNeighborhoodState state = this.getPlotNeighborhoodState(plot, pos);
                final RapierVoxelColliderData colliderData = this.colliderBakery.getPhysicsDataForBlock(this.accelerator.getBlockState(neighborChunk, pos));

                final int colliderValue = colliderData == null ? 0 : colliderData.handle() + 1;
                Rapier3D.changeBlock(this.scene.handle(), pos.getX(), pos.getY(), pos.getZ(), packBlockState(state, colliderValue));
            }

            // do it for the block without offset
            final VoxelNeighborhoodState state = this.getPlotNeighborhoodState(plot, globalBlockPos);
            final RapierVoxelColliderData colliderData = this.colliderBakery.getPhysicsDataForBlock(newState);

            final int colliderValue = colliderData == null ? 0 : colliderData.handle() + 1;
            Rapier3D.changeBlock(this.scene.handle(), x, y, z, packBlockState(state, colliderValue));
            return;
        }

        for (final Direction dir : Direction.values()) {
            final BlockPos pos = new BlockPos(globalBlockPos.getX() + dir.getStepX(), globalBlockPos.getY() + dir.getStepY(), globalBlockPos.getZ() + dir.getStepZ());
            final VoxelNeighborhoodState state = VoxelNeighborhoodState.getState(this.accelerator, pos, null);
            final RapierVoxelColliderData colliderData = this.colliderBakery.getPhysicsDataForBlock(this.level.getBlockState(pos));

            final int colliderValue = colliderData == null ? 0 : colliderData.handle() + 1;
            Rapier3D.changeBlock(this.scene.handle(), pos.getX(), pos.getY(), pos.getZ(), packBlockState(state, colliderValue));
        }

        // do it for the block without offset
        final VoxelNeighborhoodState state = VoxelNeighborhoodState.getState(this.accelerator, globalBlockPos, null);
        final RapierVoxelColliderData colliderData = this.colliderBakery.getPhysicsDataForBlock(newState);

        final int colliderValue = colliderData == null ? 0 : colliderData.handle() + 1;
        Rapier3D.changeBlock(this.scene.handle(), x, y, z, packBlockState(state, colliderValue));
    }

    /**
     * @return the real chunk backing the given plot-space block position, or null if the
     * position is outside the plot or its chunk is not loaded.
     */
    @Nullable
    private Chunk getPlotChunk(final LevelPlot plot, final BlockPos pos) {
        return plot.getChunk(plot.toLocal(new net.minecraft.util.math.ChunkPos(pos)));
    }

    /**
     * Reads a block state from the plot's own chunks (AIR if the chunk is not loaded).
     */
    private BlockState getPlotBlockState(final LevelPlot plot, final BlockPos pos) {
        final Chunk plotChunk = this.getPlotChunk(plot, pos);
        if (plotChunk == null) {
            return Blocks.AIR.defaultBlockState();
        }
        return this.accelerator.getBlockState(plotChunk, pos);
    }

    /**
     * Plot-aware equivalent of {@link VoxelNeighborhoodState#getState(LevelAccelerator, BlockPos, Chunk)}:
     * resolves the block and all six face neighbours from the plot's chunks instead of the main world.
     */
    private VoxelNeighborhoodState getPlotNeighborhoodState(final LevelPlot plot, final BlockPos pos) {
        final BlockState state = this.getPlotBlockState(plot, pos);

        if (VoxelNeighborhoodState.isLiquid(state) || BlockWithSubLevelCollisionCallback.hasCallback(state)) {
            return VoxelNeighborhoodState.CORNER;
        }

        if (!VoxelNeighborhoodState.isSolid(this.accelerator, pos, state)) {
            return VoxelNeighborhoodState.EMPTY;
        }

        if (!VoxelNeighborhoodState.isFullBlock(this.accelerator, pos, state)) {
            return VoxelNeighborhoodState.CORNER;
        }

        boolean allSolid = true;
        boolean cornerSolid = true;
        int bothSidesCount = 0;

        for (final Direction.Axis axis : Direction.Axis.values()) {
            final BlockPos nPos = pos.relative(Direction.get(Direction.AxisDirection.NEGATIVE, axis));
            final BlockPos pPos = pos.relative(Direction.get(Direction.AxisDirection.POSITIVE, axis));

            final BlockState nState = this.getPlotBlockState(plot, nPos);
            final BlockState pState = this.getPlotBlockState(plot, pPos);

            final boolean negativeSolid = VoxelNeighborhoodState.isSolid(this.accelerator, nPos, nState) && VoxelNeighborhoodState.isFullBlock(this.accelerator, nPos, nState);
            final boolean positiveSolid = VoxelNeighborhoodState.isSolid(this.accelerator, pPos, pState) && VoxelNeighborhoodState.isFullBlock(this.accelerator, pPos, pState);

            if (!negativeSolid || !positiveSolid) {
                allSolid = false;
            }

            if (negativeSolid && positiveSolid) {
                cornerSolid = false;
                bothSidesCount++;
            }
        }

        if (allSolid) {
            return VoxelNeighborhoodState.INTERIOR;
        }

        if (bothSidesCount == 1) {
            return VoxelNeighborhoodState.EDGE;
        }

        if (cornerSolid) {
            return VoxelNeighborhoodState.CORNER;
        }

        return VoxelNeighborhoodState.FACE;
    }

    @Override
    public void onStatsChanged(@NotNull final ServerSubLevel subLevel) {
        this.assertBodyValid(subLevel);
        if (!this.contains(subLevel)) {
            return;
        }

        final BoundingBox3ic plotBounds = subLevel.getPlot().getBoundingBox();
        final int id = Rapier3D.getID(subLevel);

        final Vector3dc centerOfMass = subLevel.getMassTracker().getCenterOfMass();
        if (centerOfMass != null) {
            Rapier3D.setCenterOfMass(this.scene.handle(), id, centerOfMass.x(), centerOfMass.y(), centerOfMass.z());
            Rapier3D.setMassPropertiesFrom(this.scene.handle(), id, subLevel.getMassTracker());
        }

        Rapier3D.setLocalBounds(this.scene.handle(), id, plotBounds.minX(), plotBounds.minY(), plotBounds.minZ(), plotBounds.maxX(), plotBounds.maxY(), plotBounds.maxZ());
    }

    /**
     * Teleports the physics body of a sub-level to a given position.
     *
     * @param body    the physics pipeline body to teleport
     * @param position    the new position to teleport to
     * @param orientation the new orientation to teleport to
     */
    @Override
    public void teleport(final PhysicsPipelineBody body, final Vector3dc position, final Quaterniondc orientation) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return;
        }

        Rapier3D.teleportObject(this.scene.handle(), Rapier3D.getID(body), position.x(), position.y(), position.z(), orientation.x(), orientation.y(), orientation.z(), orientation.w());
        // Java 8 compatible instanceof check with explicit cast
        if (body instanceof ServerSubLevel) {
            ServerSubLevel subLevel = (ServerSubLevel) body;
            subLevel.logicalPose().position().set(position);
            subLevel.logicalPose().orientation().set(orientation);
        }
    }

    /**
     * Adds a force at a given world position to a sub-level containing the position
     *
     * @param body the sub-level to apply the force to
     * @param position the position to apply the force at [m]
     * @param force    the force to apply [N]
     */
    @Override
    public void applyImpulse(final PhysicsPipelineBody body, final Vector3dc position, final Vector3dc force) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return;
        }

        final Vector3dc centerOfMass = body.getMassTracker().getCenterOfMass();
        Rapier3D.applyForce(this.scene.handle(), Rapier3D.getID(body), position.x() - centerOfMass.x(), position.y() - centerOfMass.y(), position.z() - centerOfMass.z(), force.x(), force.y(), force.z(), true);
    }

    /**
     * Adds a local force and torque
     *
     * @param body the sub-level to apply the force to
     * @param torque   the local torque to apply [Nm]
     */
    @Override
    public void applyLinearAndAngularImpulse(final PhysicsPipelineBody body, final Vector3dc force, final Vector3dc torque, final boolean wakeUp) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return;
        }
        Rapier3D.applyForceAndTorque(this.scene.handle(), Rapier3D.getID(body), force.x(), force.y(), force.z(), torque.x(), torque.y(), torque.z(), wakeUp);
    }

    /**
     * Adds linear and angular velocities to a sub-level
     *
     * @param body        the sub-level to apply the velocities to
     * @param linearVelocity  the linear velocity to apply [m/s]
     * @param angularVelocity the angular velocity to apply [rad/s]
     */
    @Override
    public void addLinearAndAngularVelocity(final PhysicsPipelineBody body, final Vector3dc linearVelocity, final Vector3dc angularVelocity) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return;
        }
        Rapier3D.addLinearAngularVelocities(this.scene.handle(), Rapier3D.getID(body), linearVelocity.x(), linearVelocity.y(), linearVelocity.z(), angularVelocity.x(), angularVelocity.y(), angularVelocity.z(), true);
    }

    @Override
    public Vector3d getLinearVelocity(final PhysicsPipelineBody body, final Vector3d dest) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return dest.zero();
        }
        Rapier3D.getLinearVelocity(this.scene.handle(), Rapier3D.getID(body), this.poseCache);
        return dest.set(this.poseCache);
    }

    @Override
    public Vector3d getAngularVelocity(final PhysicsPipelineBody body, final Vector3d dest) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return dest.zero();
        }
        Rapier3D.getAngularVelocity(this.scene.handle(), Rapier3D.getID(body), this.poseCache);
        return dest.set(this.poseCache);
    }

    /**
     * "Wakes up" a sub-level, indicating environmental or other changes have occurred that should resume physics for idled or sleeping sub-levels.
     *
     * @param body the sub-level to wake up
     */
    @Override
    public void wakeUp(final PhysicsPipelineBody body) {
        this.assertBodyValid(body);
        if (!this.contains(body)) {
            return;
        }

        if (!SubLevelPhysicsSystem.IN_PHYSICS_STEP) {
            Rapier3D.wakeUpObject(this.scene.handle(), Rapier3D.getID(body));
        } else {
            this.queuedWakeUps.add(body);
        }
    }

    /**
     * Adds a constraint to the engine, returning its handle
     *
     * @param bodyA     the first sub-level to constrain, or null to constrain the second sub-level to the world
     * @param bodyB     the second sub-level to constrain, or null to constrain the first sub-level to the world
     * @param configuration the configuration of the constraint
     */
    @SuppressWarnings("unchecked")
    @Nullable
    public <T extends PhysicsConstraintHandle> T addConstraint(@Nullable final PhysicsPipelineBody bodyA, @Nullable final PhysicsPipelineBody bodyB, @NotNull final PhysicsConstraintConfiguration<T> configuration) {
        if (bodyA == null && bodyB == null) {
            throw new IllegalArgumentException("Cannot add a constraint between the static world and static world");
        }

        if (bodyA == bodyB) {
            throw new IllegalArgumentException("Cannot add a constraint between a body and itself");
        }

        try {
            configuration.validate((ServerSubLevelContainer) SubLevelContainer.getContainer(this.level), bodyA, bodyB);
        } catch (final Exception e) {
            throw new IllegalArgumentException("Constraint validation failed", e);
        }

        // Java 8 compatible switch statement instead of switch expression
        T constraint = null;
        if (configuration instanceof RotaryConstraintConfiguration) {
            RotaryConstraintConfiguration config = (RotaryConstraintConfiguration) configuration;
            constraint = (T) RapierRotaryConstraintHandle.create(this.level, bodyA, bodyB, config);
        } else if (configuration instanceof FixedConstraintConfiguration) {
            FixedConstraintConfiguration config = (FixedConstraintConfiguration) configuration;
            constraint = (T) RapierFixedConstraintHandle.create(this.level, bodyA, bodyB, config);
        } else if (configuration instanceof FreeConstraintConfiguration) {
            FreeConstraintConfiguration config = (FreeConstraintConfiguration) configuration;
            constraint = (T) RapierFreeConstraintHandle.create(this.level, bodyA, bodyB, config);
        } else if (configuration instanceof GenericConstraintConfiguration) {
            GenericConstraintConfiguration config = (GenericConstraintConfiguration) configuration;
            constraint = (T) RapierGenericConstraintHandle.create(this.level, bodyA, bodyB, config);
        }

        if (!constraint.isValid()) {
            return null;
        }

        return constraint;
    }

    /**
     * Updates the config of the physics engine from a data object
     *
     * @param data the data to update from
     */
    @Override
    public void updateConfigFrom(final PhysicsConfigData data) {
        Rapier3D.configFrequencyAndDamping(data.contactSpringFrequency, data.contactSpringDampingRatio);
        Rapier3D.configSolverIterations(data.solverIterations, data.pgsIterations, data.stabilizationIterations);
        Rapier3D.configMinIslandSize(data.minDynamicBodiesPerIsland);
    }

    /**
     * @return the next runtime ID for a collider / sub-level
     */
    @Override
    public int getNextRuntimeID() {
        return Rapier3D.nextBodyID();
    }

    private void assertBodyValid(final PhysicsPipelineBody body) {
        if (body.isRemoved()) {
            throw new RuntimeException("Body has been removed");
        }
    }

    /*
    private void updateContraptionPoses() {
        final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.require(this.level);
        final double partialPhysicsTick = system.getPartialPhysicsTick();

        for (final KinematicContraption contraption : this.activeContraptions.keySet()) {
            this.updateContraptionPose(contraption, partialPhysicsTick);
        }
    }

    private void updateContraptionPose(final KinematicContraption contraption, final double partialPhysicsTick) {
        final TrackedKinematicContraption trackedContraption = this.activeContraptions.get(contraption);

        final SubLevel mountSubLevel = Sable.HELPER.getContaining(this.level, contraption.sable$getPosition());
        final Vector3dc parentCenterOfMass = mountSubLevel != null ? ((ServerSubLevel) mountSubLevel).getMassTracker().getCenterOfMass() : JOMLConversion.ZERO;

        final Vector3dc lastPosition = new Vector3d(contraption.sable$getPosition(partialPhysicsTick - 1.0f));
        final Quaterniondc lastOrientation = new Quaterniond(contraption.sable$getOrientation(partialPhysicsTick - 1.0f));

        final Vector3d pos = new Vector3d(contraption.sable$getPosition(partialPhysicsTick));
        final Quaterniondc rot = contraption.sable$getOrientation(partialPhysicsTick);

        final Vector3d linVel = pos.sub(lastPosition, new Vector3d());
        final Vector3d angVel = SableMathUtils.getAngularVelocity(lastOrientation, rot, new Vector3d());

        linVel.mul(20.0);
        angVel.mul(20.0);
        rot.transformInverse(linVel);
        rot.transformInverse(angVel);

        pos.sub(parentCenterOfMass);

        if (
                pos.distanceSquared(trackedContraption.lastUploadedPosition()) > DISTANCE_THRESHOLD * DISTANCE_THRESHOLD ||
                        linVel.distanceSquared(trackedContraption.lastUploadedLinVel()) > DISTANCE_THRESHOLD * DISTANCE_THRESHOLD ||
                        angVel.distanceSquared(trackedContraption.lastUploadedAngVel()) > DISTANCE_THRESHOLD * DISTANCE_THRESHOLD ||
                        rot.div(trackedContraption.lastUploadedOrientation(), new Quaterniond()).angle() > ANGULAR_THRESHOLD * ANGULAR_THRESHOLD
        ) {
            final MassTracker massTracker = contraption.sable$getMassTracker();
            final Vector3dc centerOfMass = massTracker.getCenterOfMass();

            final double[] centerOfMassArray = new double[]{centerOfMass.x(), centerOfMass.y(), centerOfMass.z()};
            final double[] poseArray = {pos.x(), pos.y(), pos.z(), rot.x(), rot.y(), rot.z(), rot.w()};
            final double[] velocityArray = {linVel.x(), linVel.y(), linVel.z(), angVel.x(), angVel.y(), angVel.z()};
            Rapier3D.setKinematicContraptionTransform(this.scene.handle(), trackedContraption.id(), centerOfMassArray, poseArray, velocityArray);

            trackedContraption.lastUploadedPosition().set(pos);
            trackedContraption.lastUploadedLinVel().set(linVel);
            trackedContraption.lastUploadedAngVel().set(angVel);
            trackedContraption.lastUploadedOrientation().set(rot);
        }
    }
    */

    private void processCollisionEffects() {
        this.recentCollisions.long2LongEntrySet().removeIf(entry -> this.level.getGameTime() - entry.getLongValue() > 2);

        final Vector3d localPointA = new Vector3d();
        final Vector3d localPointB = new Vector3d();
        final Vector3d localNormalA = new Vector3d();
        final Vector3d localNormalB = new Vector3d();

        final Vector3d globalPointA = new Vector3d();
        final Vector3d globalPointB = new Vector3d();

        final double[] collisions = Rapier3D.clearCollisions(this.scene.handle());

        final BlockPos.Mutable pos = new BlockPos.Mutable();
        final BlockPos.Mutable cornerPos = new BlockPos.Mutable();

        for (int i = 0; i < collisions.length / 15; i++) {
            final int startIndex = i * 15;
            final int idA = (int) collisions[startIndex];
            final int idB = (int) collisions[startIndex + 1];

            final double forceAmount = collisions[startIndex + 2];
            localNormalA.set(collisions[startIndex + 3], collisions[startIndex + 4], collisions[startIndex + 5]);
            localNormalB.set(collisions[startIndex + 6], collisions[startIndex + 7], collisions[startIndex + 8]);
            localPointA.set(collisions[startIndex + 9], collisions[startIndex + 10], collisions[startIndex + 11]);
            localPointB.set(collisions[startIndex + 12], collisions[startIndex + 13], collisions[startIndex + 14]);

            final ServerSubLevel subLevelA = this.activeSubLevels.get(idA);
            final ServerSubLevel subLevelB = this.activeSubLevels.get(idB);

            // 测试观测：把原始碰撞事件交给运动记录器（写入 .sable/motion/<name>.json 的 collisions 段），
            // 传入的是碰撞体本地坐标，记录器内部按子世界 pose 转成全局坐标。
            dev.ryanhcode.sable.test.SubLevelMotionRecorder.onCollision(subLevelA, localPointA, subLevelB, localPointB, forceAmount);

            final double minMass = Math.min(subLevelA != null ? subLevelA.getMassTracker().getMass() : Double.MAX_VALUE, subLevelB != null ? subLevelB.getMassTracker().getMass() : Double.MAX_VALUE);

            if (forceAmount > 25.0 * minMass) {
                BlockState stateA = Blocks.STONE.defaultBlockState();
                BlockState stateB = stateA;

                if (subLevelA != null) {
                    final Pose3d pose = subLevelA.logicalPose();
                    pos.set(localPointA.x + pose.rotationPoint().x, localPointA.y + pose.rotationPoint().y, localPointA.z + pose.rotationPoint().z);
                    cornerPos.set(localPointA.x + pose.rotationPoint().x + 0.5, localPointA.y + pose.rotationPoint().y + 0.5, localPointA.z + pose.rotationPoint().z + 0.5);

                    final long exists = this.recentCollisions.put(cornerPos.asLong(), this.level.getGameTime());

                    if (exists != -1) {
                        continue;
                    }

                    stateA = this.accelerator.getBlockState(pos);
                }

                if (subLevelB != null) {
                    final Pose3d pose = subLevelB.logicalPose();
                    pos.set(localPointB.x + pose.rotationPoint().x, localPointB.y + pose.rotationPoint().y, localPointB.z + pose.rotationPoint().z);
                    cornerPos.set(localPointB.x + pose.rotationPoint().x + 0.5, localPointB.y + pose.rotationPoint().y + 0.5, localPointB.z + pose.rotationPoint().z + 0.5);

                    final long exists = this.recentCollisions.put(cornerPos.asLong(), this.level.getGameTime());

                    if (exists != -1) {
                        continue;
                    }

                    stateB = this.accelerator.getBlockState(pos);
                }

                globalPointA.set(localPointA);
                globalPointB.set(localPointB);

                if (subLevelA != null) {
                    final Pose3d pose = subLevelA.logicalPose();
                    pose.orientation().transform(globalPointA).add(pose.position());
                }

                if (subLevelB != null) {
                    final Pose3d pose = subLevelB.logicalPose();
                    pose.orientation().transform(globalPointB).add(pose.position());
                }

                final BlockState state = stateB;
                // 1.16.5 signature: sendParticles(IParticleData, double x, double y, double z, int count, double xOff, double yOff, double zOff, double speed)
                this.level.sendParticles(new BlockParticleData(ParticleTypes.BLOCK, state), globalPointA.x, globalPointA.y, globalPointA.z, 2, 0.0, 0.0, 0.0, 0.1);

                final net.minecraft.util.math.vector.Vector3d position = JOMLConversion.toMojang(globalPointA);
                final float volumeScale = 0.4f;
                final SoundType soundType = state.getSoundType(this.level, pos, null);

                // 1.16.5 signature: playSound(@Nullable PlayerEntity player, double x, double y, double z, SoundEvent soundIn, SoundCategory category, float volume, float pitch)
                this.level.playSound(null, position.x, position.y, position.z, soundType.getStepSound(), SoundCategory.BLOCKS, 0.2f * volumeScale, (float) (0.6 - 0.2 + Math.random() * 0.4));
                this.level.playSound(null, position.x, position.y, position.z, soundType.getHitSound(), SoundCategory.BLOCKS, 0.2f * volumeScale, (float) (Math.random() * 0.4));
                this.level.playSound(null, position.x, position.y, position.z, soundType.getPlaceSound(), SoundCategory.BLOCKS, 0.2f * volumeScale, (float) (0.5 - 0.2 + Math.random() * 0.4));
            }
        }
    }

    // Java 8 compatible inner class instead of record
    private static class TrackedKinematicContraption {
        private final Vector3d lastUploadedPosition;
        private final Quaterniond lastUploadedOrientation;
        private final Vector3d lastUploadedLinVel;
        private final Vector3d lastUploadedAngVel;
        private final int id;

        TrackedKinematicContraption(Vector3d lastUploadedPosition, Quaterniond lastUploadedOrientation,
                                    Vector3d lastUploadedLinVel, Vector3d lastUploadedAngVel, int id) {
            this.lastUploadedPosition = lastUploadedPosition;
            this.lastUploadedOrientation = lastUploadedOrientation;
            this.lastUploadedLinVel = lastUploadedLinVel;
            this.lastUploadedAngVel = lastUploadedAngVel;
            this.id = id;
        }

        Vector3d lastUploadedPosition() {
            return lastUploadedPosition;
        }

        Quaterniond lastUploadedOrientation() {
            return lastUploadedOrientation;
        }

        Vector3d lastUploadedLinVel() {
            return lastUploadedLinVel;
        }

        Vector3d lastUploadedAngVel() {
            return lastUploadedAngVel;
        }

        int id() {
            return id;
        }
    }

}