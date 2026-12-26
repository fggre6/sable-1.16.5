package dev.ryanhcode.sable.mixin.block_properties;

import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.BlockStateConditionSet;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinition;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Mixin(BlockState.class)
public class BlockStateMixin implements BlockStateExtension {

    @Unique
    private Object[] sable$physicsProperties;

    @Unique
    private Object[] sable$propertiesStorage() {
        if (this.sable$physicsProperties == null) {
            this.sable$physicsProperties = new Object[PhysicsBlockPropertyTypes.count()];
        }
        return this.sable$physicsProperties;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T sable$getProperty(final PhysicsBlockPropertyTypes.PhysicsBlockPropertyType<T> type) {
        final Object[] storage = this.sable$propertiesStorage();
        final Object value = type.id() < storage.length ? storage[type.id()] : null;
        return value == null ? type.defaultValue() : (T) value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void sable$loadProperties(final StateContainer<Block, BlockState> stateDefinition,
                                     final PhysicsBlockPropertiesDefinition definition) {
        final Object[] storage = this.sable$propertiesStorage();
        for (final Map.Entry<ResourceLocation, Object> entry : definition.properties().entrySet()) {
            final PhysicsBlockPropertyTypes.PhysicsBlockPropertyType<?> type =
                    PhysicsBlockPropertyTypes.getPropertyType(entry.getKey());
            if (type.id() < storage.length) {
                storage[type.id()] = entry.getValue();
            }
        }

        for (final Map.Entry<BlockStateConditionSet, Map<ResourceLocation, Object>> entry :
                definition.overrides().orElse(java.util.Collections.emptyMap()).entrySet()) {
            if (!entry.getKey().matches(stateDefinition, (BlockState) (Object) this)) {
                continue;
            }
            for (final Map.Entry<ResourceLocation, Object> property : entry.getValue().entrySet()) {
                final PhysicsBlockPropertyTypes.PhysicsBlockPropertyType<?> type =
                        PhysicsBlockPropertyTypes.getPropertyType(property.getKey());
                if (type.id() < storage.length) {
                    storage[type.id()] = property.getValue();
                }
            }
        }
    }
}
