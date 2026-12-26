package dev.ryanhcode.sable.companion.math;

import org.jetbrains.annotations.Contract;
import org.joml.*;

/**
 * A read-only 3D pose, consisting of a position, rotation, and scale.
 * @since 1.0.0
 */
@SuppressWarnings("UnstableApiUsage")
public interface Pose3dc {
    @Contract(pure = true)
    Vector3dc position();

    @Contract(pure = true)
    Quaterniondc orientation();

    @Contract(pure = true)
    Vector3dc rotationPoint();

    @Contract(pure = true)
    Vector3dc scale();

    @Contract(value = "_,_->param2", mutates = "param2")
    default org.joml.Vector3d transformPosition(final Vector3dc local, final org.joml.Vector3d dest) {
        return this.orientation().transform(local.sub(this.rotationPoint(), dest).mul(this.scale())).add(this.position());
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    default org.joml.Vector3d transformPositionInverse(final Vector3dc global, final org.joml.Vector3d dest) {
        final Vector3dc s = this.scale();
        return this.orientation().transformInverse(global.sub(this.position(), dest))
                .mul(1.0 / s.x(), 1.0 / s.y(), 1.0 / s.z()).add(this.rotationPoint());
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    default org.joml.Vector3d transformNormal(final Vector3dc local, final org.joml.Vector3d dest) {
        return this.orientation().transform(local.mul(this.scale(), dest));
    }

    @Contract(value = "_,_->param2", mutates = "param2")
    default org.joml.Vector3d transformNormalInverse(final Vector3dc global, final org.joml.Vector3d dest) {
        final Vector3dc s = this.scale();
        return this.orientation().transformInverse(global, dest)
                .mul(1.0 / s.x(), 1.0 / s.y(), 1.0 / s.z());
    }

    @Contract(value = "_->param1", mutates = "param1")
    default org.joml.Vector3d transformPosition(final org.joml.Vector3d local) {
        return this.transformPosition(local, local);
    }

    @Contract(value = "_->param1", mutates = "param1")
    default org.joml.Vector3d transformPositionInverse(final org.joml.Vector3d global) {
        return this.transformPositionInverse(global, global);
    }

    @Contract(value = "_->param1", mutates = "param1")
    default org.joml.Vector3d transformNormal(final org.joml.Vector3d local) {
        return this.transformNormal(local, local);
    }

    @Contract(value = "_->param1", mutates = "param1")
    default org.joml.Vector3d transformNormalInverse(final org.joml.Vector3d global) {
        return this.transformNormalInverse(global, global);
    }

    @Contract(value = "_,_,_->param3", mutates = "param3")
    default Pose3d lerp(final Pose3dc pose, final double frac, final Pose3d dest) {
        this.position().lerp(pose.position(), frac, dest.position());
        this.orientation().nlerp(pose.orientation(), frac, dest.orientation());
        this.rotationPoint().lerp(pose.rotationPoint(), frac, dest.rotationPoint());
        this.scale().lerp(pose.scale(), frac, dest.scale());
        return dest;
    }

    @Contract(value = "_->param1", mutates = "param1")
    default Matrix4d bakeIntoMatrix(final Matrix4d dest) {
        final Vector3dc rotationPoint = this.rotationPoint();
        return dest.identity()
                .translate(this.position())
                .rotate(this.orientation())
                .scale(this.scale())
                .translate(-rotationPoint.x(), -rotationPoint.y(), -rotationPoint.z());
    }

    @Contract(pure = true)
    default boolean withinTolerance(final Pose3d pose3d, final double distanceTolerance, final double angularTolerance) {
        return this.position().distanceSquared(pose3d.position()) <= distanceTolerance * distanceTolerance
                && this.rotationPoint().distanceSquared(pose3d.rotationPoint()) <= distanceTolerance * distanceTolerance
                && this.orientation().div(pose3d.orientation(), new Quaterniond()).angle() <= angularTolerance;
    }
}