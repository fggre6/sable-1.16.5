package dev.ryanhcode.sable.physics.config.block_properties;

import com.mojang.serialization.Codec;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * All default physics block properties
 */
public class PhysicsBlockPropertyTypes {
    private static final Map<ResourceLocation, PhysicsBlockPropertyType<?>> REGISTRY = new HashMap<>();

    /**
     * The mass of a block in [kpg]
     */
    public static final PhysicsBlockPropertyType<Double> MASS = register(Sable.sablePath("mass"), Codec.DOUBLE, 1.0);
    /**
     * The volume of a block, used for buoyancy
     */
    public static final PhysicsBlockPropertyType<Double> VOLUME = register(Sable.sablePath("volume"), Codec.DOUBLE, 1.0);
    /**
     * The restitution of a block
     */
    public static final PhysicsBlockPropertyType<Double> RESTITUTION = register(Sable.sablePath("restitution"), Codec.DOUBLE, 0.0);
    /**
     * The friction multiplier of a block
     */
    public static final PhysicsBlockPropertyType<Double> FRICTION = register(Sable.sablePath("friction"), Codec.DOUBLE, 1.0);
    /**
     * If this block is fragile
     */
    public static final PhysicsBlockPropertyType<Boolean> FRAGILE = register(Sable.sablePath("fragile"), Codec.BOOL, false);
    /**
     * The floating material {@link ResourceLocation} this block should have
     */
    public static final PhysicsBlockPropertyType<ResourceLocation> FLOATING_MATERIAL = register(Sable.sablePath("floating_material"), ResourceLocation.CODEC, null);
    /**
     * The scale / multiplier of the effects caused by the floating material for this block
     */
    public static final PhysicsBlockPropertyType<Double> FLOATING_SCALE = register(Sable.sablePath("floating_scale"), Codec.DOUBLE, 1.0);

    public static void register() {
        // no-op
    }

    /**
     * Registers a physics block property.
     *
     * @param id    The id of the property
     * @param codec The codec defining serialization/deserialization for the property
     * @param defaultValue The default value of the property
     * @return The registered property
     */
    private static <T> PhysicsBlockPropertyType<T> register(final ResourceLocation id, final Codec<T> codec, final T defaultValue) {
        if (REGISTRY.containsKey(id)) {
            throw new IllegalArgumentException(String.format("Duplicate physics block property: %s", id));
        }

        final PhysicsBlockPropertyType<T> type = new PhysicsBlockPropertyType<>(REGISTRY.size(), codec, defaultValue);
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
     * Gets the codec for a property.
     *
     * @param id The id of the property
     * @return The codec for the property
     */
    public static Codec<Object> getPropertyCodec(final ResourceLocation id) {
        final PhysicsBlockPropertyType<?> property = REGISTRY.get(id);

        if (property != null) {
            //noinspection unchecked
            return (Codec<Object>) property.codec;
        }

        throw new IllegalArgumentException(String.format("Unknown physics block property: %s", id));
    }

    /**
     * Gets a property type
     *
     * @param id The id of the property
     * @return The property type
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
        private final Codec<T> codec;
        private final T defaultValue;

        public PhysicsBlockPropertyType(int id, Codec<T> codec, T defaultValue) {
            this.id = id;
            this.codec = codec;
            this.defaultValue = defaultValue;
        }

        public int id() { return this.id; }

        public Codec<T> codec() { return this.codec; }

        public T defaultValue() { return this.defaultValue; }

        public PhysicsBlockPropertyType<T> get() {
            return this;
        }
    }

}
