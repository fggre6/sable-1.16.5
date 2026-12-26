package dev.ryanhcode.sable.mixin.block_properties;

import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockState.class)
public class BlockStateMixin implements BlockStateExtension {

    @Override
    public <T> T sable$getProperty(final PhysicsBlockPropertyTypes.PhysicsBlockPropertyType<T> type) {
        return type.defaultValue();
    }

}