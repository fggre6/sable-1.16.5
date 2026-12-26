package foundry.veil.api.client.render.shader.block;

import java.nio.ByteBuffer;
import java.util.function.BiConsumer;

/**
 * Veil shim - Dynamic shader block for 1.16.5.
 */
public class DynamicShaderBlock<T> {

    private T value;
    private int size;

    public DynamicShaderBlock(BufferBinding binding, int size, BiConsumer<T, ByteBuffer> writer) {
        this.size = size;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public T getValue() {
        return value;
    }

    public void set(T value) {
        this.value = value;
    }

    public void free() {
        // No-op
    }

    /**
     * Buffer binding types for shader blocks.
     */
    public enum BufferBinding {
        UNIFORM,
        SHADER_STORAGE
    }
}