package dev.ryanhcode.sable.companion.math;

import org.jetbrains.annotations.Contract;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import java.text.NumberFormat;

/**
 * A read-write 3D pose, consisting of a position, rotation, and scale.
 * @since 1.0.0
 */
@SuppressWarnings("UnstableApiUsage")
public final class Pose3d implements Pose3dc {
    private final Vector3d position;
    private final Quaterniond orientation;
    private final Vector3d rotationPoint;
    private final Vector3d scale;

    public Pose3d(final Vector3d position, final Quaterniond orientation, final Vector3d rotationPoint, final Vector3d scale) {
        this.position = position;
        this.orientation = orientation;
        this.rotationPoint = rotationPoint;
        this.scale = scale;
    }

    public Pose3d() {
        this.position = new Vector3d();
        this.orientation = new Quaterniond();
        this.rotationPoint = new Vector3d();
        this.scale = new Vector3d(1.0);
    }

    public Pose3d(final Pose3dc pose) {
        this.position = new Vector3d(pose.position());
        this.orientation = new Quaterniond(pose.orientation());
        this.rotationPoint = new Vector3d(pose.rotationPoint());
        this.scale = new Vector3d(pose.scale());
    }

    @Contract(value = "_->this", mutates = "this")
    public Pose3d set(final Pose3dc pose) {
        this.position.set(pose.position());
        this.orientation.set(pose.orientation());
        this.rotationPoint.set(pose.rotationPoint());
        this.scale.set(pose.scale());
        return this;
    }

    @Contract(value = "_,_->this", mutates = "this")
    public Pose3d lerp(final Pose3dc pose, final double frac) {
        return this.lerp(pose, frac, this);
    }

    @Override
    public Vector3d position() {
        return this.position;
    }

    @Override
    public Quaterniond orientation() {
        return this.orientation;
    }

    @Override
    public Vector3d rotationPoint() {
        return this.rotationPoint;
    }

    @Override
    public Vector3d scale() {
        return this.scale;
    }

    @Override
    public String toString() {
        final NumberFormat numberFormat = NumberFormat.getInstance();
        return String.format("Pose3d{position=%s, orientation=%s, rotationPoint=%s, scale=%s}",
                this.position.toString(numberFormat),
                this.orientation.toString(numberFormat),
                this.rotationPoint.toString(numberFormat),
                this.scale.toString(numberFormat));
    }
}