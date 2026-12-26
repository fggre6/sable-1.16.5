package dev.ryanhcode.sable.api.block.propeller;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.util.math.vector.Vector3d;
public interface BlockEntitySubLevelPropellerActor extends BlockEntitySubLevelActor {

    org.joml.Vector3d THRUST_VECTOR = new org.joml.Vector3d();
    org.joml.Vector3d THRUST_POSITION = new org.joml.Vector3d();

    BlockEntityPropeller getPropeller();

    @Override
    default void sable$physicsTick(final ServerSubLevel subLevel, final RigidBodyHandle handle, final double timeStep) {
        final BlockEntityPropeller prop = this.getPropeller();

        if (prop.isActive()) {
            final org.joml.Vector3d thrustDirection = org.joml.Vector3d.atLowerCornerOf(prop.getBlockDirection().getNormal());
            this.applyForces(subLevel, thrustDirection, timeStep);
        }
    }

    default void applyForces(final ServerSubLevel subLevel, final org.joml.Vector3d thrustDirection, final double timeStep) {
        final BlockEntityPropeller prop = this. getPropeller();
        final org.joml.Vector3d thrust = thrustDirection.scale(prop.getScaledThrust() * timeStep);

        THRUST_POSITION.set(JOMLConversion.atCenterOf(prop.getBlockPos()));
        THRUST_VECTOR.set(thrust.x, thrust.y, thrust.z);

        final QueuedForceGroup forceGroup = subLevel.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get());
        forceGroup.applyAndRecordPointForce(new org.joml.Vector3d(THRUST_POSITION), new org.joml.Vector3d(THRUST_VECTOR));
    }
}