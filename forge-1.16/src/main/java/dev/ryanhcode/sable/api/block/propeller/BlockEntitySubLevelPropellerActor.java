package dev.ryanhcode.sable.api.block.propeller;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

public interface BlockEntitySubLevelPropellerActor extends BlockEntitySubLevelActor {

    org.joml.Vector3d THRUST_VECTOR = new org.joml.Vector3d();
    org.joml.Vector3d THRUST_POSITION = new org.joml.Vector3d();

    BlockEntityPropeller getPropeller();

    // 1.16.5: BlockEntitySubLevelActor has no sable$physicsTick, so this is an extension method.
    default void sable$physicsTick(final ServerSubLevel subLevel, final RigidBodyHandle handle, final double timeStep) {
        final BlockEntityPropeller prop = this.getPropeller();

        if (prop.isActive()) {
            final org.joml.Vector3d thrustDirection = JOMLConversion.atLowerCornerOf(prop.getBlockDirection().getNormal());
            this.applyForces(subLevel, thrustDirection, timeStep);
            // 1.16.5: ServerSubLevel has no getOrCreateQueuedForceGroup and applyQueuedForces is a stub;
            // apply the recorded point impulse directly through the physics handle.
            if (handle != null && handle.isValid()) {
                handle.applyImpulseAtPoint(THRUST_POSITION, THRUST_VECTOR);
            }
        }
    }

    default void applyForces(final ServerSubLevel subLevel, final org.joml.Vector3d thrustDirection, final double timeStep) {
        final BlockEntityPropeller prop = this.getPropeller();
        // 1.16.5: JOML Vector3d uses mul(), not Mojang Vec3d#scale().
        final org.joml.Vector3d thrust = thrustDirection.mul(prop.getScaledThrust() * timeStep);

        THRUST_POSITION.set(JOMLConversion.atCenterOf(prop.getBlockPos()));
        THRUST_VECTOR.set(thrust.x, thrust.y, thrust.z);

        // 1.16.5: no ServerSubLevel#getOrCreateQueuedForceGroup; use a transient group
        // solely to compute and record the impulse (queued forces are not consumed yet).
        final QueuedForceGroup forceGroup = new QueuedForceGroup(subLevel);
        forceGroup.applyAndRecordPointForce(new org.joml.Vector3d(THRUST_POSITION), new org.joml.Vector3d(THRUST_VECTOR));
    }
}
