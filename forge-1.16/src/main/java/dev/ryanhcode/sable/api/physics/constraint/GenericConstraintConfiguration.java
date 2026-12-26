package dev.ryanhcode.sable.api.physics.constraint;

import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;

import java.util.EnumSet;
import java.util.Set;

/**
 * A configuration for a generic constraint, with per-axis hard locks and re-anchorable local frames.
 *
 * @param pos1         the position in world space assumed to be inside the plot of the first sub-level (ex. a block position).
 * @param pos2         the position in world space assumed to be inside the plot of the second sub-level (ex. a block position).
 * @param orientation1 the local orientation of the joint frame on the first sub-level.
 * @param orientation2 the local orientation of the joint frame on the second sub-level.
 * @param lockedAxes   the set of axes hard-locked by the solver; empty matches a free constraint.
 * @since 1.1.0
 */
public class GenericConstraintConfiguration implements PhysicsConstraintConfiguration<GenericConstraintHandle>  {
    private final Vector3dc pos1;
    private final Vector3dc pos2;
    private final Quaterniondc orientation1;
    private final Quaterniondc orientation2;
    private final Set<ConstraintJointAxis> lockedAxes;

    public GenericConstraintConfiguration(Vector3dc pos1, Vector3dc pos2, Quaterniondc orientation1, Quaterniondc orientation2, Set<ConstraintJointAxis> lockedAxes) {
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.orientation1 = orientation1;
        this.orientation2 = orientation2;
        this.lockedAxes = lockedAxes;
    }

    public Vector3dc pos1() { return this.pos1; }

    public Vector3dc pos2() { return this.pos2; }

    public Quaterniondc orientation1() { return this.orientation1; }

    public Quaterniondc orientation2() { return this.orientation2; }

    public Set<ConstraintJointAxis> lockedAxes() { return this.lockedAxes; }


    public GenericConstraintConfiguration(final Vector3dc pos1, final Vector3dc pos2, final Quaterniondc orientation1, final Quaterniondc orientation2) {
        this(pos1, pos2, orientation1, orientation2, EnumSet.noneOf(ConstraintJointAxis.class));
    }

    @Override
    public void validate(final ServerSubLevelContainer container, final PhysicsPipelineBody bodyA, final PhysicsPipelineBody bodyB) {
        PhysicsConstraintConfiguration.validateAnchors(container, bodyA, bodyB, this.pos1, this.pos2);
    }

}