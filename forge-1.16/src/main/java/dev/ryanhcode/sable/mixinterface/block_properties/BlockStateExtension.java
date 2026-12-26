package dev.ryanhcode.sable.mixinterface.block_properties;

import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import net.minecraft.block.BlockState;

public interface BlockStateExtension {
    <T> T sable$getProperty(PhysicsBlockPropertyTypes.PhysicsBlockPropertyType<T> type);
}