package dev.ryanhcode.sable.api.physics.force;

import dev.ryanhcode.sable.api.physics.mass.MassData;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public class ForceTotal {

    private final Vector3d temp = new Vector3d();
    private final Vector3d lastLocalForce = new Vector3d();
    private final Vector3d lastLocalTorque = new Vector3d();
    private final Vector3d localForce = new Vector3d();
    private final Vector3d localTorque = new Vector3d();

    public void reset() {
        this.localForce.set(0.0, 0.0, 0.0);
        this.localTorque.set(0.0, 0.0, 0.0);
    }

    public void applyForceTotal(final ForceTotal other) {
        this.localForce.add(other.localForce);
        this.localTorque.add(other.localTorque);
    }

    public void applyLinearAndAngularImpulse(final Vector3dc impulse, final Vector3dc torque) {
        this.localForce.add(impulse);
        this.localTorque.add(torque);
    }

    public void applyLinearImpulse(final Vector3dc impulse) {
        this.localForce.add(impulse);
    }

    public void applyAngularImpulse(final Vector3dc impulse) {
        this.localTorque.add(impulse);
    }

    public void applyTorqueImpulse(final Vector3dc torque) {
        this.applyAngularImpulse(torque);
    }

    public void applyImpulseAtPoint(final MassData massTracker, final Vector3dc position, final Vector3dc force) {
        this.localForce.add(force);
        position.sub(massTracker.getCenterOfMass(), this.temp);
        this.localTorque.add(this.temp.cross(force));
    }

    public Vector3d getLocalForce() {
        return this.localForce;
    }

    public Vector3d getLocalTorque() {
        return this.localTorque;
    }
}
