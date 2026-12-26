package dev.ryanhcode.sable.api.block;

import net.minecraft.block.BlockState;
import org.joml.Vector3d;

/**
 * An interface for sub-classes of {@link net.minecraft.world.level.block.entity.TileEntity} to provide angular momentum
 * when mounted on a sub-level.
 */
public interface BlockEntitySubLevelReactionWheel {
    /**
     * Get the angular velocity of this reaction wheel, in radians per second.
     * The total angular momentum given to the sublevel is this velocity scaled by inertia and mass.
     *
     * @param angularVelocity Angular velocity to be set, using {@link org.joml.Vector3d#set(double, double, double)} or similar
     */
    void sable$getAngularVelocity(Vector3d angularVelocity);

    /**
     * The default block state getter for block entities
     * @return The block state for this block entity
     */
    BlockState getBlockState();
}