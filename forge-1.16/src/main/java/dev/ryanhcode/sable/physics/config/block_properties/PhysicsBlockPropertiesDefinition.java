package dev.ryanhcode.sable.physics.config.block_properties;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The definition of the physics block properties for a block
 */
public class PhysicsBlockPropertiesDefinition {
    private final ResourceLocation selector;
    private final int priority;
    private final Map<ResourceLocation, Object> properties;
    private final Optional<Map<BlockStateConditionSet, Map<ResourceLocation, Object>>> overrides;

    public PhysicsBlockPropertiesDefinition(ResourceLocation selector, int priority, Map<ResourceLocation, Object> properties, Optional<Map<BlockStateConditionSet, Map<ResourceLocation, Object>>> overrides) {
        this.selector = selector;
        this.priority = priority;
        this.properties = properties;
        this.overrides = overrides;
    }

    public ResourceLocation selector() { return this.selector; }

    public int priority() { return this.priority; }

    public Map<ResourceLocation, Object> properties() { return this.properties; }

    public Optional<Map<BlockStateConditionSet, Map<ResourceLocation, Object>>> overrides() { return this.overrides; }

    public static final Codec<Map<ResourceLocation, Object>> PROPERTIES_CODEC =
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.STRING).xmap(
                    stringMap -> {
                        Map<ResourceLocation, Object> result = new HashMap<>();
                        for (Map.Entry<ResourceLocation, String> entry : stringMap.entrySet()) {
                            result.put(entry.getKey(), entry.getValue());
                        }
                        return result;
                    },
                    objMap -> {
                        Map<ResourceLocation, String> result = new HashMap<>();
                        for (Map.Entry<ResourceLocation, Object> entry : objMap.entrySet()) {
                            result.put(entry.getKey(), String.valueOf(entry.getValue()));
                        }
                        return result;
                    }
            );

    public static final Codec<PhysicsBlockPropertiesDefinition> CODEC =
            RecordCodecBuilder.create(i -> i.group(
                    ResourceLocation.CODEC.fieldOf("selector").forGetter(def -> def.selector),
                    Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("priority", 1000).forGetter(def -> def.priority),
                    PROPERTIES_CODEC.fieldOf("properties").forGetter(def -> def.properties)
            ).apply(i, (selector, priority, properties) ->
                    new PhysicsBlockPropertiesDefinition(selector, priority, properties, Optional.empty())
            ));

    @Override
    public int hashCode() {
        return Objects.hash(this.selector);
    }

    @Override
    public String toString() {
        return String.format("PhysicsBlockPropertiesDefinition{selector=%s, properties=%s}", this.selector, this.properties);
    }
}