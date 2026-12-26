package dev.ryanhcode.sable.api.physics.mass;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.util.SableMathUtils;
import net.minecraft.world.server.ServerWorld;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.*;

import java.util.Objects;

public class MergedMassTracker implements MassData {
    private final MassTracker selfTracker;
    private final ServerSubLevel subLevel;
    private double mass;
    private final Matrix3d inertiaTensor = new Matrix3d().zero();
    private double inverseMass;
    private final Matrix3d inverseInertiaTensor = new Matrix3d().zero();
    private @Nullable Vector3d centerOfMass;

    private double lastMass;
    private @Nullable Vector3d lastCenterOfMass;
    private @Nullable Matrix3d lastInertiaTensor;

    public MergedMassTracker(@NotNull final ServerSubLevel subLevel, final MassTracker selfTracker) {
        this.subLevel = subLevel;
        this.selfTracker = selfTracker;
    }

    public void update(final float partialPhysicsTick) {
        if (this.selfTracker.getCenterOfMass() == null) {
            return;
        }

        this.mass = this.selfTracker.getMass();
        this.centerOfMass = this.selfTracker.getCenterOfMass().mul(this.getMass(), new Vector3d());

        this.centerOfMass.mul(1 / this.getMass());

        this.inertiaTensor.set(this.selfTracker.getInertiaTensor());
        final Vector3d localShift = this.centerOfMass.sub(this.selfTracker.getCenterOfMass(), new Vector3d());

        if (localShift.lengthSquared() > 0.0) {
            SableMathUtils.fmaInertiaTensor(localShift, this.selfTracker.getMass(), this.inertiaTensor);
        }

        this.inverseMass = 1.0 / this.mass;
        this.inertiaTensor.invert(this.inverseInertiaTensor);

        this.uploadData();
        this.setPreviousValues();
    }

    private void uploadData() {
        if (this.centerOfMass != null && (this.mass != this.lastMass ||
                !Objects.equals(this.lastCenterOfMass, this.centerOfMass) ||
                !Objects.equals(this.lastInertiaTensor, this.inertiaTensor))) {
            if (this.lastCenterOfMass == null || this.lastInertiaTensor == null) {
                this.lastCenterOfMass = new Vector3d(this.centerOfMass);
                this.lastInertiaTensor = new Matrix3d(this.inertiaTensor);
            }

            final ServerWorld level = this.subLevel.getLevel();
            final SubLevelContainer container = SubLevelContainer.getContainer(level);
            final ServerSubLevelContainer serverContainer = (ServerSubLevelContainer) container;
            final SubLevelPhysicsSystem physicsSystem = serverContainer.physicsSystem();

            final Vector3d movement = this.centerOfMass.sub(this.lastCenterOfMass, new Vector3d());

            physicsSystem.updatePose(this.subLevel);
            final Pose3d pose = this.subLevel.logicalPose();
            physicsSystem.getPipeline().teleport(this.subLevel, pose.position().add(pose.orientation().transform(movement)), pose.orientation());
            pose.rotationPoint().set(this.centerOfMass);
            physicsSystem.getPipeline().onStatsChanged(this.subLevel);
        }
    }

    private void setPreviousValues() {
        if (this.centerOfMass == null) {
            this.lastCenterOfMass = null;
            this.lastInertiaTensor = null;
        } else {
            if (this.lastCenterOfMass == null) {
                this.lastCenterOfMass = new Vector3d();
                this.lastInertiaTensor = new Matrix3d().zero();
            }
            this.lastCenterOfMass.set(this.centerOfMass);
            this.lastInertiaTensor.set(this.inertiaTensor);
        }

        this.lastMass = this.mass;
    }

    @Override
    public double getInverseMass() {
        return this.inverseMass;
    }

    @Override
    public Matrix3dc getInverseInertiaTensor() {
        return this.inverseInertiaTensor;
    }

    @Override
    public Matrix3dc getInertiaTensor() {
        return this.inertiaTensor;
    }

    @Override
    public double getMass() {
        return this.mass;
    }

    @Override
    public Vector3dc getCenterOfMass() {
        return this.centerOfMass;
    }

    public MassTracker getSelfMassTracker() {
        return this.selfTracker;
    }
}
