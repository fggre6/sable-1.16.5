package dev.ryanhcode.sable.api.physics;

import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.object.box.BoxHandle;
import dev.ryanhcode.sable.api.physics.object.box.BoxPhysicsObject;
import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.physics.config.PhysicsConfigData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.util.math.SectionPos;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.ChunkSection;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public interface PhysicsPipeline {

    void init(Vector3dc gravity, double universalDrag);

    void dispose();

    void prePhysicsTicks();

    void physicsTick(double timeStep);

    void postPhysicsTicks();

    void tick();

    default boolean contains(final PhysicsPipelineBody body) {
        return false;
    }

    default void add(final ServerSubLevel subLevel, final Pose3dc pose) {
    }

    default void remove(final ServerSubLevel subLevel) {
    }

    default void updateConfigFrom(final PhysicsConfigData config) {
    }

    @ApiStatus.OverrideOnly
    Pose3d readPose(PhysicsPipelineBody body, Pose3d dest);

    void teleport(PhysicsPipelineBody body, Vector3dc position, Quaterniondc orientation);

    void applyImpulse(PhysicsPipelineBody body, Vector3dc position, Vector3dc force);

    void applyLinearAndAngularImpulse(PhysicsPipelineBody body, Vector3dc force, Vector3dc torque, boolean wakeUp);

    default void addLinearAndAngularVelocity(final PhysicsPipelineBody body, final Vector3dc linearVelocity, final Vector3dc angularVelocity) {

    }

    default void resetVelocity(final PhysicsPipelineBody body) {
        this.addLinearAndAngularVelocity(body, this.getLinearVelocity(body, new Vector3d()).negate(), this.getAngularVelocity(body, new Vector3d()).negate());
    }

    default Vector3d getLinearVelocity(final PhysicsPipelineBody body, final Vector3d dest) {
        return dest.zero();
    }

    default Vector3d getAngularVelocity(final PhysicsPipelineBody body, final Vector3d dest) {
        return dest.zero();
    }

    void wakeUp(PhysicsPipelineBody body);

    int getNextRuntimeID();

    default void handleChunkSectionAddition(final ChunkSection chunk, final int x, final int y, final int z, final boolean uploadDataIfGlobal) {
    }

    default void handleChunkSectionRemoval(final int x, final int y, final int z) {
    }

    default void handleBlockChange(final SectionPos sectionPos, final ChunkSection chunk, final int x, final int y, final int z, final BlockState oldState, final BlockState newState) {
    }

    default void onStatsChanged(final ServerSubLevel subLevel) {
    }

    default BoxHandle addBox(final BoxPhysicsObject box) {
        throw new UnsupportedOperationException("This pipeline does not support box physics objects");
    }

    default RopeHandle addRope(final RopePhysicsObject rope) {
        throw new UnsupportedOperationException("This pipeline does not support rope physics objects");
    }

    /**
     * 1.16.5 degraded: rotary constraints between sub-levels are not wired into the
     * Rapier pipeline yet. The command API is restored but acts as a no-op.
     */
    default void addConstraint(final ServerSubLevel subLevel1, final ServerSubLevel subLevel2,
                               final RotaryConstraintConfiguration config) {
    }

}
