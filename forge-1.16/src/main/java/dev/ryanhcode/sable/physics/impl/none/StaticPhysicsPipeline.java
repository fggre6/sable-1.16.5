package dev.ryanhcode.sable.physics.impl.none;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;

public class StaticPhysicsPipeline implements PhysicsPipeline {

    @Override
    public void init(final Vector3dc gravity, final double universalDrag) {
    }

    @Override
    public void dispose() {
    }

    @Override
    public void prePhysicsTicks() {
    }

    @Override
    public void physicsTick(final double timeStep) {
    }

    @Override
    public void postPhysicsTicks() {
    }

    @Override
    public void tick() {
    }

    @Override
    public Pose3d readPose(final PhysicsPipelineBody body, final Pose3d dest) {
        if (body instanceof ServerSubLevel) {
            return dest.set(((ServerSubLevel) body).logicalPose());
        }
        return dest;
    }

    @Override
    public void teleport(final PhysicsPipelineBody body, final Vector3dc position, final Quaterniondc orientation) {
        if (body instanceof ServerSubLevel) {
            final ServerSubLevel subLevel = (ServerSubLevel) body;
            subLevel.logicalPose().position().set(position);
            subLevel.logicalPose().orientation().set(orientation);
        }
    }

    @Override
    public void applyImpulse(final PhysicsPipelineBody body, final Vector3dc position, final Vector3dc force) {
    }

    @Override
    public void applyLinearAndAngularImpulse(final PhysicsPipelineBody body, final Vector3dc force, final Vector3dc torque, final boolean wakeUp) {
    }

    @Override
    public void wakeUp(final PhysicsPipelineBody body) {
    }

    @Override
    public int getNextRuntimeID() {
        return 0;
    }
}
