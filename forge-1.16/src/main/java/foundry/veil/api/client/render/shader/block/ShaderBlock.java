package foundry.veil.api.client.render.shader.block;

import java.nio.ByteBuffer;
import java.util.function.BiConsumer;

/**
 * Veil shim - Shader block factory for 1.16.5.
 */
public class ShaderBlock {

    public static <T> DynamicShaderBlock<T> dynamic(DynamicShaderBlock.BufferBinding binding, int size, BiConsumer<T, ByteBuffer> writer) {
        return new DynamicShaderBlock<>(binding, size, writer);
    }
}