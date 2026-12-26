package foundry.veil.platform.registry;

import java.util.function.Supplier;

/**
 * Veil shim - Registry object wrapper for 1.16.5.
 */
public class RegistryObject<T> {

    private final T value;

    private RegistryObject(T value) {
        this.value = value;
    }

    public static <T> RegistryObject<T> of(T value) {
        return new RegistryObject<>(value);
    }

    public static <T> RegistryObject<T> of(Supplier<T> supplier) {
        return new RegistryObject<>(supplier.get());
    }

    public T get() {
        return value;
    }
}