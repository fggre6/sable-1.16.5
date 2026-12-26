package foundry.veil.platform.registry;

import net.minecraft.util.RegistryKey;
import net.minecraft.util.registry.Registry;

import java.util.function.Supplier;

/**
 * Veil shim - Registration provider for 1.16.5 Forge.
 * Wraps Forge DeferredRegister pattern.
 */
public class RegistrationProvider<T> {

    private final Registry<T> vanillaRegistry;
    private final String modId;

    private RegistrationProvider(RegistryKey<Registry<T>> key, String modId) {
        this.modId = modId;
        this.vanillaRegistry = (Registry<T>) Registry.REGISTRY.get(key.getRegistryName());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> RegistrationProvider<T> get(RegistryKey<Registry<T>> key, String modId) {
        return new RegistrationProvider<>(key, modId);
    }

    public Registry<T> asVanillaRegistry() {
        return vanillaRegistry;
    }

    public RegistryObject<T> register(net.minecraft.util.ResourceLocation id, Supplier<T> supplier) {
        T value = supplier.get();
        Registry.register(vanillaRegistry, id, value);
        return RegistryObject.of(value);
    }
}