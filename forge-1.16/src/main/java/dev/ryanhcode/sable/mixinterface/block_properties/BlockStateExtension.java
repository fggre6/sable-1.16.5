package dev.ryanhcode.sable.mixinterface.block_properties;

import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinition;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;

public interface BlockStateExtension {
    <T> T sable$getProperty(PhysicsBlockPropertyTypes.PhysicsBlockPropertyType<T> type);

    void sable$loadProperties(StateContainer<Block, BlockState> stateDefinition, PhysicsBlockPropertiesDefinition definition);
}
