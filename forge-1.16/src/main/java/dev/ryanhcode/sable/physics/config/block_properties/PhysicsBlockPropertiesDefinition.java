package dev.ryanhcode.sable.physics.config.block_properties;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.ResourceLocation;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The definition of the physics block properties for a block or block tag
 */
public class PhysicsBlockPropertiesDefinition {
    private final ResourceLocation selector;
    private final boolean tag;
    private final int priority;
    private final Map<ResourceLocation, Object> properties;
    private final Map<BlockStateConditionSet, Map<ResourceLocation, Object>> overrides;

    public PhysicsBlockPropertiesDefinition(final ResourceLocation selector, final boolean tag, final int priority,
                                            final Map<ResourceLocation, Object> properties,
                                            final Map<BlockStateConditionSet, Map<ResourceLocation, Object>> overrides) {
        this.selector = selector;
        this.tag = tag;
        this.priority = priority;
        this.properties = properties;
        this.overrides = overrides;
    }

    public static PhysicsBlockPropertiesDefinition fromJson(final JsonElement json) {
        if (!json.isJsonObject()) {
            throw new IllegalArgumentException("Physics block properties definition must be a JSON object");
        }
        final JsonObject object = json.getAsJsonObject();
        final String rawSelector = object.get("selector").getAsString();
        final boolean tag = rawSelector.startsWith("#");
        final ResourceLocation selector = new ResourceLocation(tag ? rawSelector.substring(1) : rawSelector);
        final int priority = object.has("priority") ? object.get("priority").getAsInt() : 1000;

        final Map<ResourceLocation, Object> properties = parseProperties(object.getAsJsonObject("properties"));
        final Map<BlockStateConditionSet, Map<ResourceLocation, Object>> overrides = new LinkedHashMap<>();
        if (object.has("overrides") && object.get("overrides").isJsonObject()) {
            for (final Map.Entry<String, JsonElement> entry : object.getAsJsonObject("overrides").entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    throw new IllegalArgumentException("Override for " + entry.getKey() + " must be a JSON object");
                }
                overrides.put(BlockStateConditionSet.parse(entry.getKey()), parseProperties(entry.getValue().getAsJsonObject()));
            }
        }

        return new PhysicsBlockPropertiesDefinition(selector, tag, priority, properties, overrides);
    }

    private static Map<ResourceLocation, Object> parseProperties(final JsonObject object) {
        final Map<ResourceLocation, Object> result = new HashMap<>();
        for (final Map.Entry<String, JsonElement> entry : object.entrySet()) {
            final ResourceLocation id = new ResourceLocation(entry.getKey());
            result.put(id, PhysicsBlockPropertyTypes.parseValue(id, entry.getValue()));
        }
        return result;
    }

    public ResourceLocation selector() { return this.selector; }

    public boolean tag() { return this.tag; }

    public int priority() { return this.priority; }

    public Map<ResourceLocation, Object> properties() { return this.properties; }

    public Optional<Map<BlockStateConditionSet, Map<ResourceLocation, Object>>> overrides() {
        return this.overrides.isEmpty() ? Optional.empty() : Optional.of(this.overrides);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.selector);
    }

    @Override
    public String toString() {
        return String.format("PhysicsBlockPropertiesDefinition{selector=%s, properties=%s}", this.selector, this.properties);
    }
}
