package dev.ryanhcode.sable.physics.config.block_properties;

import com.google.gson.JsonElement;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * All default physics block properties
 */
public class PhysicsBlockPropertyTypes {
    private static final Map<ResourceLocation, PhysicsBlockPropertyType<?>> REGISTRY = new HashMap<>();

    /**
     * The mass of a block in [kg]
     */
    public static final PhysicsBlockPropertyType<Double> MASS = register(Sable.sablePath("mass"), 1.0, JsonElement::getAsDouble);
    /**
     * The volume of a block, used for buoyancy
     */
    public static final PhysicsBlockPropertyType<Double> VOLUME = register(Sable.sablePath("volume"), 1.0, JsonElement::getAsDouble);
    /**
     * The restitution of a block
     */
    public static final PhysicsBlockPropertyType<Double> RESTITUTION = register(Sable.sablePath("restitution"), 0.0, JsonElement::getAsDouble);
    /**
     * The friction multiplier of a block
     */
    public static final PhysicsBlockPropertyType<Double> FRICTION = register(Sable.sablePath("friction"), 1.0, JsonElement::getAsDouble);
    /**
     * If this block is fragile
     */
    public static final PhysicsBlockPropertyType<Boolean> FRAGILE = register(Sable.sablePath("fragile"), false, JsonElement::getAsBoolean);
    /**
     * The floating material {@link ResourceLocation} this block should have
     */
    public static final PhysicsBlockPropertyType<ResourceLocation> FLOATING_MATERIAL = register(
            Sable.sablePath("floating_material"), null, json -> new ResourceLocation(json.getAsString()));
    /**
     * The scale / multiplier of the effects caused by the floating material for this block
     */
    public static final PhysicsBlockPropertyType<Double> FLOATING_SCALE = register(Sable.sablePath("floating_scale"), 1.0, JsonElement::getAsDouble);
    /**
     * The inertia vector override of a block
     */
    public static final PhysicsBlockPropertyType<Vector3d> INERTIA = register(
            Sable.sablePath("inertia"), null, PhysicsBlockPropertyTypes::parseVector3d);

    public static void register() {
        // no-op: static fields register themselves on class load
    }

    private static Vector3d parseVector3d(final JsonElement json) {
        if (!json.isJsonArray() || json.getAsJsonArray().size() != 3) {
            throw new IllegalArgumentException("Expected a 3-element inertia array, got: " + json);
        }
        return new Vector3d(
                json.getAsJsonArray().get(0).getAsDouble(),
                json.getAsJsonArray().get(1).getAsDouble(),
                json.getAsJsonArray().get(2).getAsDouble());
    }

    private static <T> PhysicsBlockPropertyType<T> register(final ResourceLocation id, final T defaultValue, final Function<JsonElement, T> parser) {
        if (REGISTRY.containsKey(id)) {
            throw new IllegalArgumentException(String.format("Duplicate physics block property: %s", id));
        }

        final PhysicsBlockPropertyType<T> type = new PhysicsBlockPropertyType<>(REGISTRY.size(), parser, defaultValue);
        REGISTRY.put(id, type);
        return type;
    }

    /**
     * The count of registered properties
     */
    public static int count() {
        return REGISTRY.size();
    }

    /**
     * Parses a JSON property value using the registered property type
     */
    public static Object parseValue(final ResourceLocation id, final JsonElement json) {
        final PhysicsBlockPropertyType<?> property = REGISTRY.get(id);
        if (property == null) {
            throw new IllegalArgumentException(String.format("Unknown physics block property: %s", id));
        }
        return property.parse(json);
    }

    /**
     * Gets a property type
     */
    public static PhysicsBlockPropertyType<?> getPropertyType(final ResourceLocation id) {
        final PhysicsBlockPropertyType<?> property = REGISTRY.get(id);
        if (property != null) {
            return property;
        }
        throw new IllegalArgumentException(String.format("Unknown physics block property: %s", id));
    }

    public static class PhysicsBlockPropertyType<T> {
        private final int id;
        private final Function<JsonElement, T> parser;
        private final T defaultValue;

        public PhysicsBlockPropertyType(final int id, final Function<JsonElement, T> parser, final T defaultValue) {
            this.id = id;
            this.parser = parser;
            this.defaultValue = defaultValue;
        }

        public int id() { return this.id; }

        public T defaultValue() { return this.defaultValue; }

        public T parse(final JsonElement json) { return this.parser.apply(json); }

        public PhysicsBlockPropertyType<T> get() {
            return this;
        }
    }
}
