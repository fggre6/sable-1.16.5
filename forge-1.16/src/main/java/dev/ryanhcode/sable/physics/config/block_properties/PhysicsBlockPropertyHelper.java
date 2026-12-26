package dev.ryanhcode.sable.physics.config.block_properties;

import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.FloatingBlockMaterialDataHandler;
import dev.ryanhcode.sable.physics.floating_block.FloatingBlockMaterial;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockReader;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;

public class PhysicsBlockPropertyHelper {

    /**
     * Gets the mass of a block in [kpg]
     *
     * @param level The level
     * @param pos   The position of the block
     * @param state The state of the block
     * @return The mass of the block
     */
    public static double getMass(final IBlockReader level, final BlockPos pos, final BlockState state) {
        final boolean solid = state.getMaterial().isSolid();

        if (!solid) {
            return 0.0;
        }

        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.MASS.get());
    }

    /**
     * Gets the inertia of a block, if specified
     *
     * @param level The level
     * @param pos   The position of the block
     * @param state The state of the block
     * @return The inertia of the block
     */
    @Nullable
    public static Vector3d getInertia(final IBlockReader level, final BlockPos pos, final BlockState state) {
        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.INERTIA.get());
    }

    /**
     * Gets the friction multiplier of a block
     *
     * @param state The state of the block
     * @return The friction multiplier of the block
     */
    public static double getFriction(final BlockState state) {
        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.FRICTION.get());
    }

    /**
     * Gets the buoyancy volume multiplier of a block
     *
     * @param state The state of the block
     * @return The buoyancy volume of the block
     */
    public static double getVolume(final BlockState state) {
        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.VOLUME.get());
    }

    /**
     * Gets the restitution of a block
     *
     * @param state The state of the block
     * @return The restitution of the block
     */
    public static double getRestitution(final BlockState state) {
        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.RESTITUTION.get());
    }

    /**
     * Gets the scale of the floating of a block
     * @param state The state of the block
     * @return The floating multiplier of the block
     */
    public static double getFloatingScale(final BlockState state) {
        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.FLOATING_SCALE.get());
    }

    /**
     * Gets the floating material of a block
     * @param state The state of the block
     * @return The floating material of the block
     */
    public static FloatingBlockMaterial getFloatingMaterial(final BlockState state) {
        final ResourceLocation location = ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.FLOATING_MATERIAL.get());
        if (location == null)
            return null;
        return FloatingBlockMaterialDataHandler.allMaterials.get(location);
    }

}
