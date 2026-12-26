package dev.ryanhcode.sable.api.sublevel;

import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.floating_block.FloatingClusterContainer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import org.joml.Quaterniond;
import org.joml.Vector3dc;

import java.util.Map;

public interface KinematicContraption {

    void sable$getLocalBounds(final BoundingBox3i bounds);
    IBlockReader sable$blockGetter();
    MassTracker sable$getMassTracker();
    Vector3dc sable$getPosition(double partialTick);
    Quaterniond sable$getOrientation(double partialTick);
    /**
     * 1.16.5: BlockSubLevelLiftProvider.LiftProviderContext does not exist (1.20+ record),
     * so lift provider context mapping is degraded to the provider interface itself.
     * No active 1.16.5 code consumes this method.
     */
    Map<BlockPos, BlockSubLevelLiftProvider> sable$liftProviders();
    FloatingClusterContainer sable$getFloatingClusterContainer();

    boolean sable$shouldCollide();

    boolean sable$isValid();

    default Vector3dc sable$getPosition() {
        return this.sable$getPosition(1.0f);
    }

    default Quaterniond sable$getOrientation() {
        return this.sable$getOrientation(1.0f);
    }

    default Pose3d sable$getLocalPose(final Pose3d dest, final double partialTick) {
        dest.rotationPoint().set(this.sable$getMassTracker().getCenterOfMass());
        dest.position().set(this.sable$getPosition(partialTick));
        dest.orientation().set(this.sable$getOrientation(partialTick));
        dest.scale().set(1.0);
        return dest;
    }
}