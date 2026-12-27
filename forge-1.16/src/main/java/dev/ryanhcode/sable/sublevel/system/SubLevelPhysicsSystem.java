package dev.ryanhcode.sable.sublevel.system;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.SableConfig;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineProvider;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder;
import dev.ryanhcode.sable.mixinterface.toast.SableToastableServer;
import dev.ryanhcode.sable.physics.config.PhysicsConfigData;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.platform.SableEventPublishPlatform;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import dev.ryanhcode.sable.sublevel.plot.ServerLevelPlot;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.crash.CrashReport;
import net.minecraft.crash.CrashReportCategory;
import net.minecraft.crash.ReportedException;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.NotNull;
import org.joml.Math;
import org.joml.Quaterniond;

import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

/**
 * Runs a physics pipeline on sub-levels.
 */
public class SubLevelPhysicsSystem implements SubLevelObserver {

    /**
     * Default capacity in a physics chunk for sub-levels
     */
    public static final int DEFAULT_RESIDENT_CAPACITY = 8;

    /**
     * If tickets are used for queries
     */
    public static final boolean USE_TICKETS_FOR_QUERIES = false;
    /**
     * If we are currently inside a physics step
     */
    public static boolean IN_PHYSICS_STEP = false;
    /**
     * TODO: Nuke this for threading
     */
    public static SubLevelPhysicsSystem currentlySteppingSystem;
    /**
     * The current physics pipeline.
     */
    private final PhysicsPipeline pipeline;
    /**
     * The level that this system is running on.
     */
    private final ServerWorld level;
    /**
     * Punch cooldowns for every player
     */
    private final Object2IntMap<UUID> punchCooldowns = new Object2IntOpenHashMap<>();
    /** 1.16.5: main-world section -> last game time uploaded to Rapier's global octree. */
    private final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap uploadedMainSections = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
    /**
     * The current physics config
     */
    private final PhysicsConfigData config = new PhysicsConfigData();

    /**
     * For allocation optimization
     */
    private final Pose3d storagePose = new Pose3d();
    /**
     * If physics should be paused.
     */
    private boolean paused;
    /**
     * The substep / physics tick we're currently on
     */
    private int currentSubstep;

    /**
     * Creates a new physics system.
     */
    public SubLevelPhysicsSystem(final ServerWorld level) {
        this.level = level;

        Sable.LOGGER.info("Creating physics pipeline for {} using {}", level.dimension(), PhysicsPipelineProvider.INSTANCE.getClass().getSimpleName());
        this.pipeline = PhysicsPipelineProvider.INSTANCE.createPipeline(level);
    }

    /**
     * @return the physics system associated with a level, or null if none
     */
    public static SubLevelPhysicsSystem get(final World level) {
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container instanceof ServerSubLevelContainer) {
            final ServerSubLevelContainer serverContainer = (ServerSubLevelContainer) container;
            return serverContainer.physicsSystem();
        }

        return null;
    }

    /**
     * @return the physics system associated with a level, or null if none
     */
    public static @NotNull SubLevelPhysicsSystem require(final World level) {
        final SubLevelContainer container = SubLevelContainer.getContainer(level);

        if (container instanceof ServerSubLevelContainer) {
            final ServerSubLevelContainer serverContainer = (ServerSubLevelContainer) container;
            return Objects.requireNonNull(serverContainer.physicsSystem());
        }

        throw new IllegalArgumentException("Sub-level container not found");
    }

    public static SubLevelPhysicsSystem getCurrentlySteppingSystem() {
        if (SubLevelPhysicsSystem.currentlySteppingSystem == null) {
            throw new IllegalStateException("No physics system is currently stepping");
        }
        return SubLevelPhysicsSystem.currentlySteppingSystem;
    }

    /**
     * Initializes the physics pipeline.
     */
    public void initialize() {
        final org.joml.Vector3d gravity = new org.joml.Vector3d(0, -9.81, 0);
        final double universalDrag = 0.0;

        this.config.updateFromConfig();
        this.pipeline.init(gravity, universalDrag);
        this.pipeline.updateConfigFrom(this.config);
    }

    /**
     * Signals that the physics config has been updated
     */
    public void onConfigUpdated() {
        this.pipeline.updateConfigFrom(this.config);
    }

    /**
     * Called after a sub-level is added to a {@link SubLevelContainer}.
     *
     * @param subLevel the sub-level that was added
     */
    @Override
    public void onSubLevelAdded(final SubLevel subLevel) {
        if (subLevel instanceof ServerSubLevel) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            serverSubLevel.buildMassTracker();
            this.pipeline.add(serverSubLevel, serverSubLevel.logicalPose());
        } else {
            throw new UnsupportedOperationException("Client sub-levels are not supported by the physics system. How did we end up here?");
        }
    }

    /**
     * Called before a sub-level is removed from a {@link SubLevelContainer}.
     *
     * @param subLevel the sub-level that will be removed
     */
    @Override
    public void onSubLevelRemoved(final SubLevel subLevel, final SubLevelRemovalReason reason) {
        if (subLevel instanceof ServerSubLevel) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            this.pipeline.remove(serverSubLevel);
        } else {
            throw new UnsupportedOperationException("Client sub-levels are not supported by the physics system");
        }
    }

    /**
     * Called every tick for each {@link SubLevelContainer}.
     *
     * @param sidelessContainer the sub-level container that is ticking
     */
    @Override
    public void tick(final SubLevelContainer sidelessContainer) {
        final ServerSubLevelContainer container = (ServerSubLevelContainer) sidelessContainer;
        this.tickPunchCooldowns();

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            if (!(subLevel instanceof ServerSubLevel)) continue;
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            serverSubLevel.updateLastPose();
            for (final BlockEntitySubLevelActor actor : serverSubLevel.getPlot().getBlockEntityActors()) {
                actor.sable$tick(serverSubLevel);
            }
        }

        // 1.16.5: upload main-world terrain around active sub-levels into Rapier's global
        // octree (global=true path). The 1.21 PhysicsChunkTicketManager that normally drives
        // this is excluded from the build, so without this the octree stays empty and every
        // sub-level falls straight through the ground into the void.
        this.uploadMainWorldTerrain(container);

        this.pipeline.tick();

        if (!this.paused) {
            SubLevelPhysicsSystem.currentlySteppingSystem = this;

            // tick the pipeline physics
            try {
                this.tickPipelinePhysics(container);
            } catch (final Exception e) {
                final CrashReport crashReport = CrashReport.forThrowable(e, "Sable ticking physics");
                final CrashReportCategory crashReportCategory = crashReport.addCategory("Current physics state");
                crashReportCategory.setDetail("Dimension", this.level.dimension());
                throw new net.minecraft.crash.ReportedException(crashReport);
            }

            SubLevelPhysicsSystem.currentlySteppingSystem = null;
        }
    }

    /**
     * Minimal 1.16.5 replacement for the excluded PhysicsChunkTicketManager: upload the
     * main-world chunk sections surrounding each active sub-level into Rapier's global
     * octree so sub-level rigid bodies collide with terrain instead of falling into the void.
     * Sections already uploaded are cached and refreshed periodically; expired sections are
     * removed from the octree.
     */
    private void uploadMainWorldTerrain(final ServerSubLevelContainer container) {
        final long now = this.level.getGameTime();
        final ServerSubLevelContainer holder = (ServerSubLevelContainer) SubLevelContainer.getContainer(this.level);
        if (holder == null) {
            return;
        }
        final int chunkRadius = 3; // 3 chunks (48 blocks) around each sub-level pose
        final int minSectionY = 0;              // 1.16.5 min build height = 0
        final int maxSectionY = 255 >> 4;       // 1.16.5 max build height = 256
        final boolean diag = now % 100 < 2;
        int uploaded = 0;
        String sampleCoord = "";

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            if (subLevel instanceof ServerSubLevel && subLevel.isRemoved()) {
                continue;
            }
            final org.joml.Vector3dc pos = subLevel.logicalPose().position();
            final int centerX = (int) java.lang.Math.floor(pos.x()) >> 4;
            final int centerZ = (int) java.lang.Math.floor(pos.z()) >> 4;

            for (int cx = centerX - chunkRadius; cx <= centerX + chunkRadius; cx++) {
                for (int cz = centerZ - chunkRadius; cz <= centerZ + chunkRadius; cz++) {
                    // Skip plot storage chunks (they belong to sub-levels, not the main world).
                    if (holder.inBounds(cx, cz)) {
                        continue;
                    }
                    if (!this.level.hasChunk(cx, cz)) {
                        continue;
                    }
                    final Chunk chunk = this.level.getChunk(cx, cz);
                    final ChunkSection[] sections = chunk.getSections();
                    for (int sectionY = minSectionY; sectionY <= maxSectionY && sectionY < sections.length; sectionY++) {
                        final ChunkSection section = sections[sectionY];
                        if (section == null || section.isEmpty()) {
                            continue;
                        }
                        final long key = SectionPos.asLong(cx, sectionY, cz);
                        final Long lastUpload = this.uploadedMainSections.get(key);
                        // Re-upload every 40 ticks to pick up terrain edits; first time always uploads.
                        if (lastUpload != null && now - lastUpload < 40L) {
                            continue;
                        }
                        this.pipeline.handleChunkSectionAddition(section, cx, sectionY, cz, false);
                        this.uploadedMainSections.put(key, now);
                        uploaded++;
                        if (sampleCoord.isEmpty()) sampleCoord = cx + "," + sectionY + "," + cz;
                    }
                }
            }
        }
        if (diag) {
            Sable.LOGGER.info("[SABLE-TERRAIN] tick={}, uploadedMainSections={}, uploadedThisTick={}, sample={}",
                    now, this.uploadedMainSections.size(), uploaded, sampleCoord);
        }

        // Expire sections not refreshed for 200 ticks so Rapier's octree doesn't grow unbounded.
        final ObjectIterator<Long2LongMap.Entry> iter = this.uploadedMainSections.long2LongEntrySet().iterator();
        while (iter.hasNext()) {
            final Long2LongMap.Entry entry = iter.next();
            if (now - entry.getLongValue() > 200L) {
                final long key = entry.getLongKey();
                this.pipeline.handleChunkSectionRemoval(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key));
                iter.remove();
            }
        }
    }

    private void tickPipelinePhysics(final ServerSubLevelContainer container) {
        this.pipeline.prePhysicsTicks();

        for (this.currentSubstep = 0; this.currentSubstep < this.config.substepsPerTick; this.currentSubstep++) {
            final double substepTimeStep = 1.0 / 20.0 / this.config.substepsPerTick;

            for (final SubLevel subLevel : container.getAllSubLevels()) {
                if (!(subLevel instanceof ServerSubLevel)) continue;
                final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
                if (serverSubLevel.isRemoved()) continue;
                // Skip sub-levels not yet in the physics pipeline (deferred add).
                if (!this.pipeline.contains(serverSubLevel)) continue;
                serverSubLevel.prePhysicsTickBegin();
            }

            for (final SubLevel subLevel : container.getAllSubLevels()) {
                if (!(subLevel instanceof ServerSubLevel)) continue;
                final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
                if (serverSubLevel.isRemoved()) continue;
                // Skip sub-levels not yet in the physics pipeline (deferred add).
                if (!this.pipeline.contains(serverSubLevel)) continue;
                serverSubLevel.updateMergedMassData((float) this.getPartialPhysicsTick());
            }

            for (final SubLevel subLevel : container.getAllSubLevels()) {
                if (!(subLevel instanceof ServerSubLevel)) continue;
                final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
                if (serverSubLevel.isRemoved()) continue;
                // Skip sub-levels not yet in the physics pipeline (deferred add).
                if (!this.pipeline.contains(serverSubLevel)) continue;
                serverSubLevel.prePhysicsTick(this, this.getPhysicsHandle(serverSubLevel), substepTimeStep);
            }

            for (final SubLevel subLevel : container.getAllSubLevels()) {
                if (!(subLevel instanceof ServerSubLevel)) continue;
                final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
                if (serverSubLevel.isRemoved()) continue;
                // Skip sub-levels not yet in the physics pipeline (deferred add).
                if (!this.pipeline.contains(serverSubLevel)) continue;
                serverSubLevel.applyQueuedForces(this, this.getPhysicsHandle(serverSubLevel), substepTimeStep);
            }

            IN_PHYSICS_STEP = true;
            this.pipeline.physicsTick(substepTimeStep);
            IN_PHYSICS_STEP = false;

            container.processSubLevelRemovals();
            this.updateAllPoses(container);
        }

        this.pipeline.postPhysicsTicks();
        this.currentSubstep = this.config.substepsPerTick;
    }

    private void updateAllPoses(final ServerSubLevelContainer container) {
        for (final SubLevel subLevel : container.getAllSubLevels()) {
            if (!(subLevel instanceof ServerSubLevel)) continue;
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            if (serverSubLevel.isRemoved()) continue;

            // Skip sub-levels that have not been added to the physics pipeline yet.
            // This can happen when onSubLevelAdded deferred pipeline.add() due to null center of mass.
            if (!this.pipeline.contains(serverSubLevel)) continue;

            this.updatePose(serverSubLevel);
        }
    }

    /**
     * Updates the pose of a {@link ServerSubLevel} from the current {@link PhysicsPipeline}, updating relevant data.
     *
     * @param serverSubLevel the sub-level to update
     */
    public void updatePose(final ServerSubLevel serverSubLevel) {
        this.pipeline.readPose(serverSubLevel, this.storagePose);

        {
            final org.joml.Vector3d position = this.storagePose.position();
            final Quaterniond orientation = this.storagePose.orientation();

            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("PHYSICS",
                    "updatePose: subLevel=%s, readPose.pos=(%.2f,%.2f,%.2f), oldLogicalPos=(%.2f,%.2f,%.2f), lastPos=(%.2f,%.2f,%.2f)",
                    serverSubLevel,
                    position.x(), position.y(), position.z(),
                    serverSubLevel.logicalPose().position().x(), serverSubLevel.logicalPose().position().y(), serverSubLevel.logicalPose().position().z(),
                    serverSubLevel.lastPose().position().x(), serverSubLevel.lastPose().position().y(), serverSubLevel.lastPose().position().z());

            if (Double.isNaN(position.x) ||
                    Double.isNaN(position.y) ||
                    Double.isNaN(position.z) ||
                    Double.isNaN(orientation.x) ||
                    Double.isNaN(orientation.y) ||
                    Double.isNaN(orientation.z) ||
                    Double.isNaN(orientation.w)) {
                Sable.LOGGER.info("Invalid position {} or orientation {} received for sub-level {} from pipeline.", this.storagePose.position(), this.storagePose.orientation(), serverSubLevel);
                if (!this.recoverSubLevel(serverSubLevel)) {
                    return;
                }
                this.pipeline.readPose(serverSubLevel, this.storagePose);
            }
        }

        final Pose3d logicalPose = serverSubLevel.logicalPose();
        logicalPose.position().set(this.storagePose.position());
        logicalPose.orientation().set(this.storagePose.orientation());

        // Update latest velocities
        logicalPose.position().sub(serverSubLevel.lastPose().position(), serverSubLevel.latestLinearVelocity);

        final Quaterniond difference = logicalPose.orientation().difference(serverSubLevel.lastPose().orientation(), new Quaterniond()).conjugate();
        final org.joml.Vector3d angularVelocity = serverSubLevel.latestAngularVelocity.set(difference.x, difference.y, difference.z);
        if (angularVelocity.lengthSquared() <= 1E-15)
            angularVelocity.mul(2.0 / difference.w);
        else {
            angularVelocity.normalize().mul(2.0 * Math.safeAcos(difference.w));
        }

        // [m/t] to [m/s]
        serverSubLevel.latestLinearVelocity.mul(20.0);
        serverSubLevel.latestAngularVelocity.mul(20.0);
    }

    /**
     * Attempts to recover a sub-level that the pipeline messed up the state for (ex. NaNs)
     * Will remove and re-add it to the pipeline.
     *
     * @param serverSubLevel the sub-level to recover
     */
    public boolean recoverSubLevel(final ServerSubLevel serverSubLevel) {
        Sable.LOGGER.info("Attempting to recover physics state for sub-level {}. Removing and re-adding from pipeline.", serverSubLevel);

        final MinecraftServer server = this.level.getServer();
        if (server instanceof SableToastableServer) {
            final SableToastableServer toastable = (SableToastableServer) server;
            toastable.sable$reportSubLevelPhysicsFailure(serverSubLevel);
        }

        // The sub-level has NaN'ed!
        // We need to remove it and re-add from the physics world.
        this.pipeline.remove(serverSubLevel);

        serverSubLevel.buildMassTracker();

        // Critical: verify center of mass before re-adding to physics pipeline.
        // If center of mass is null, the sub-level has no solid blocks and cannot
        // be represented in Rapier's physics engine (would cause "No center of mass for body!" panic).
        if (serverSubLevel.getMassTracker().getCenterOfMass() == null) {
            Sable.LOGGER.info("Sub-level recovery: center of mass is null after rebuild. Removing sub-level.");
            SubLevelContainer.getContainer(this.level).removeSubLevel(serverSubLevel, SubLevelRemovalReason.REMOVED);
            return false;
        }

        this.pipeline.add(serverSubLevel, serverSubLevel.logicalPose());

        final ServerLevelPlot plot = serverSubLevel.getPlot();

        for (final PlotChunkHolder holder : plot.getLoadedChunks()) {
            final Chunk chunk = holder.getChunk();
            final ChunkPos global = chunk.getPos();

            final ChunkSection[] levelChunkSections = chunk.getSections();
            for (int i = 0; i < levelChunkSections.length; i++) {
                final ChunkSection section = levelChunkSections[i];

                if (!section.isEmpty()) {
                    final int sectionY = i;
                    this.pipeline.handleChunkSectionAddition(section, global.x, sectionY, global.z, true);
                }
            }
        }

        return true;
    }

    private void tickPunchCooldowns() {
        // Decrement punch cooldowns
        final ObjectIterator<Object2IntMap.Entry<UUID>> punchCooldownIter = this.punchCooldowns.object2IntEntrySet().iterator();

        while (punchCooldownIter.hasNext()) {
            final Object2IntMap.Entry<UUID> entry = punchCooldownIter.next();
            final int cooldown = entry.getIntValue() - 1;

            if (cooldown <= 0) {
                punchCooldownIter.remove();
            } else {
                entry.setValue(cooldown);
            }
        }
    }

    public boolean tryPunch(final UUID player, final int cooldownAttempt) {
        final int cooldown = this.punchCooldowns.getOrDefault(player, 0);

        if (cooldown > 0) {
            return false;
        }

        final int newCooldown = Math.max(SableConfig.SUB_LEVEL_PUNCH_COOLDOWN_TICKS.get(), cooldownAttempt);
        this.punchCooldowns.put(player, newCooldown);
        return true;
    }

    /**
     * @return the physics pipeline
     */
    public PhysicsPipeline getPipeline() {
        return this.pipeline;
    }

    /**
     * Gets a physics handle for a sub-level
     *
     * @param subLevel the sub-level to get the handle for
     * @return the physics handle for the sub-level
     */
    public RigidBodyHandle getPhysicsHandle(@NotNull final ServerSubLevel subLevel) {
        return new RigidBodyHandle(Objects.requireNonNull(subLevel), this);
    }

    /**
     * Handles a block change in the world.
     *
     * @param sectionPos the section position
     * @param section    the chunk section
     * @param localX     the local x position
     * @param localY     the local y position
     * @param localZ     the local z position
     * @param oldState   the old block state
     * @param newState   the new block state
     */
    public void handleBlockChange(final SectionPos sectionPos, final ChunkSection section, final int localX, final int localY, final int localZ, final BlockState oldState, final BlockState newState) {
        final ChunkPos chunk = sectionPos.chunk();
        final LevelPlot plot = ((SubLevelContainerHolder) this.level).sable$getPlotContainer().getPlot(chunk);

        final int x = (sectionPos.x() << 4) + localX;
        final int y = (sectionPos.y() << 4) + localY;
        final int z = (sectionPos.z() << 4) + localZ;
        final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(this.level, sectionPos);
        final BlockPos globalBlockPos = new BlockPos(x, y, z);

        if (subLevel != null) {
            this.updateMassDataFromBlockChange(subLevel, globalBlockPos, oldState, newState, !IN_PHYSICS_STEP);
        }
        this.pipeline.handleBlockChange(sectionPos, section, localX, localY, localZ, oldState, newState);
    }

    /**
     * Wakes up all sub-levels that intersect with the given block position.
     *
     * @param x the x position
     * @param y the y position
     * @param z the z position
     */
    public void wakeUpObjectsAt(final int x, final int y, final int z) {
        final BoundingBox3d bounds = new BoundingBox3d(x - 0.1, y - 0.1, z - 0.1, x + 1.1, y + 1.1, z + 1.1);
        final Iterable<SubLevel> intersectingSubLevels = Sable.HELPER.getAllIntersecting(this.level, bounds);

        for (final SubLevel intersectingSubLevel : intersectingSubLevels) {
            if (intersectingSubLevel instanceof ServerSubLevel) {
                final ServerSubLevel intersectingServerSubLevel = (ServerSubLevel) intersectingSubLevel;
                if (intersectingServerSubLevel.isRemoved())
                    continue;

                this.pipeline.wakeUp(intersectingServerSubLevel);
            }
        }
    }

    public void updateMassDataFromBlockChange(final SubLevel subLevel, final BlockPos globalBlockPos, final BlockState oldState, final BlockState newState, final boolean notifyPipeline) {
        if ((subLevel instanceof ServerSubLevel)) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;

            final net.minecraft.util.math.vector.Vector3d oldInertia = oldState.isAir() ? null : PhysicsBlockPropertyHelper.getInertia(this.level, globalBlockPos, oldState);
            final net.minecraft.util.math.vector.Vector3d inertia = newState.isAir() ? null : PhysicsBlockPropertyHelper.getInertia(this.level, globalBlockPos, newState);

            final double oldMass = oldState.isAir() ? 0.0 : PhysicsBlockPropertyHelper.getMass(this.level, globalBlockPos, oldState);
            final double mass = newState.isAir() ? 0.0 : PhysicsBlockPropertyHelper.getMass(this.level, globalBlockPos, newState);

            if (mass != oldMass || (newState != oldState && (oldMass != 0.0 || mass != 0.0)) || oldInertia != inertia) {
                final World level = subLevel.getLevel();
                final MassTracker massTracker = serverSubLevel.getSelfMassTracker();

                if (mass != 0.0) massTracker.addBlockMass(level, newState, globalBlockPos, mass, inertia);
                if (oldMass != 0.0) massTracker.addBlockMass(level, oldState, globalBlockPos, -oldMass, oldInertia);

                if (!subLevel.isRemoved() && massTracker.isInvalid()) {
                    serverSubLevel.getPlot().destroyAllBlocks();
                    serverSubLevel.markRemoved();
                    return;
                }

                if (notifyPipeline) {
                    serverSubLevel.updateMergedMassData((float) this.getPartialPhysicsTick());
                    this.pipeline.onStatsChanged(serverSubLevel);
                }
            }
        }
    }

    /**
     * Returns the current fraction between the last physics tick and the next one.
     *
     * @return 0.0 - 1.0, 0.0 at beginning of the physics tick and (substeps - 1) / (substeps) at the last substep in the tick
     */
    public double getPartialPhysicsTick() {
        return (double) (this.currentSubstep + 1) / this.config.substepsPerTick;
    }

    /**
     * @return whether the physics system is currently paused or not
     */
    public boolean getPaused() {
        return this.paused;
    }

    /**
     * @param paused whether the physics system should be paused or not
     */
    public void setPaused(final boolean paused) {
        this.paused = paused;
    }

    /**
     * Queries all intersecting sub-levels with the given bounds.
     *
     * @param bounds the bounds to query
     * @return the intersecting sub-levels
     */
    public Iterable<SubLevel> queryIntersecting(final BoundingBox3dc bounds) {
        final SubLevelContainer container = SubLevelContainer.getContainer(this.level);
        assert container != null : "No sub-level container found for level that somehow also has a physics system";

        return container.queryIntersecting(bounds);
    }

    /**
     * @return the current physics config
     */
    public PhysicsConfigData getConfig() {
        return this.config;
    }

    public ServerWorld getLevel() {
        return this.level;
    }

    /**
     * @return the next runtime ID from the physics pipeline
     */
    public int getNextRuntimeID() {
        return this.pipeline.getNextRuntimeID();
    }
}