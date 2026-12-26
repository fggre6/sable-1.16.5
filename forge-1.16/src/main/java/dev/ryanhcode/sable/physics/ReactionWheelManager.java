package dev.ryanhcode.sable.physics;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelReactionWheel;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;

public class ReactionWheelManager {
    private static final org.joml.Vector3d totalLocalAngularMomentum = new org.joml.Vector3d();
    private static final org.joml.Vector3d temp = new org.joml.Vector3d();
    private final ServerSubLevel subLevel;
    private final org.joml.Vector3d previousAngularMomentum = new org.joml.Vector3d();
    private final ForceTotal forceTotal = new ForceTotal();

    public ReactionWheelManager(final ServerSubLevel subLevel) {
        this.subLevel = subLevel;
    }

    public void physicsTick(final RigidBodyHandle handle) {
        if (!this.needsTicking())
            return;

        totalLocalAngularMomentum.zero();
        // 1.16.5: ServerLevelPlot#getBlockEntityReactionWheelMap() is not ported, so no wheels
        // are collected here; wheelChanged() still maintains previousAngularMomentum when called.
        this.subLevel.logicalPose().orientation().transform(totalLocalAngularMomentum);
        final org.joml.Vector3d impulse = totalLocalAngularMomentum.sub(this.previousAngularMomentum, temp);

        this.subLevel.logicalPose().orientation().transformInverse(impulse);
        this.forceTotal.applyAngularImpulse(impulse);
        // 1.16.5: RigidBodyHandle has no applyForcesAndReset(ForceTotal); apply the accumulated
        // local force/torque impulses directly and reset the accumulator.
        handle.applyLinearAndAngularImpulse(this.forceTotal.getLocalForce(), this.forceTotal.getLocalTorque());
        this.forceTotal.reset();

        this.previousAngularMomentum.set(totalLocalAngularMomentum);
    }

    public boolean needsTicking() {
        // 1.16.5: ServerLevelPlot#getBlockEntityReactionWheels() is not ported.
        return this.previousAngularMomentum.lengthSquared() > 0;
    }

    public void wheelChanged(final BlockPos pos, final BlockEntitySubLevelReactionWheel wheel, final boolean add) {
        this.addWheelMomentumToLocalVector(pos, wheel, totalLocalAngularMomentum.zero());
        this.subLevel.logicalPose().orientation().transform(totalLocalAngularMomentum);
        if (add)
            this.previousAngularMomentum.add(totalLocalAngularMomentum);
        else
            this.previousAngularMomentum.sub(totalLocalAngularMomentum);
    }

    void addWheelMomentumToLocalVector(final BlockPos pos, final BlockEntitySubLevelReactionWheel wheel, final org.joml.Vector3d v) {
        wheel.sable$getAngularVelocity(temp.zero());
        // 1.16.5: PhysicsBlockPropertyHelper#getInertia returns Mojang Vector3d, not JOML.
        final Vector3d blockInertia = PhysicsBlockPropertyHelper.getInertia(this.subLevel.getLevel(), pos, wheel.getBlockState());
        if (blockInertia == null)
            temp.mul(1 / 6.0);//default block inertia
        else
            temp.mul(blockInertia.x, blockInertia.y, blockInertia.z);
        v.fma(PhysicsBlockPropertyHelper.getMass(this.subLevel.getLevel(), pos, wheel.getBlockState()), temp);
    }
}