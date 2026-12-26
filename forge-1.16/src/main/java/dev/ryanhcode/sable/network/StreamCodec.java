package dev.ryanhcode.sable.network;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.BiFunction;

/**
 * Stub StreamCodec interface to replace net.minecraft.network.StreamCodec (1.21+ only).
 * Provides basic encode/decode functionality for network packets.
 */
public interface StreamCodec<B, T> {

    void encode(B buffer, T value);

    T decode(B buffer);

    static <B, T> StreamCodec<B, T> of(BiConsumer<B, T> encoder, Function<B, T> decoder) {
        return new StreamCodec<B, T>() {
            @Override
            public void encode(B buffer, T value) {
                encoder.accept(buffer, value);
            }

            @Override
            public T decode(B buffer) {
                return decoder.apply(buffer);
            }
        };
    }

    static <B, T, A> StreamCodec<B, T> composite(
            StreamCodec<? super B, A> codecA,
            Function<T, A> getterA,
            Function<A, T> constructor) {
        return new StreamCodec<B, T>() {
            @Override
            public void encode(B buffer, T value) {
                codecA.encode(buffer, getterA.apply(value));
            }

            @Override
            public T decode(B buffer) {
                return constructor.apply(codecA.decode(buffer));
            }
        };
    }

    static <B, T, A, C> StreamCodec<B, T> composite(
            StreamCodec<? super B, A> codecA,
            Function<T, A> getterA,
            StreamCodec<? super B, C> codecC,
            Function<T, C> getterC,
            BiFunction<A, C, T> constructor) {
        return new StreamCodec<B, T>() {
            @Override
            public void encode(B buffer, T value) {
                codecA.encode(buffer, getterA.apply(value));
                codecC.encode(buffer, getterC.apply(value));
            }

            @Override
            public T decode(B buffer) {
                A a = codecA.decode(buffer);
                C c = codecC.decode(buffer);
                return constructor.apply(a, c);
            }
        };
    }

    static <B, T, A, C, D> StreamCodec<B, T> composite(
            StreamCodec<? super B, A> codecA,
            Function<T, A> getterA,
            StreamCodec<? super B, C> codecC,
            Function<T, C> getterC,
            StreamCodec<? super B, D> codecD,
            Function<T, D> getterD,
            TriFunction<A, C, D, T> constructor) {
        return new StreamCodec<B, T>() {
            @Override
            public void encode(B buffer, T value) {
                codecA.encode(buffer, getterA.apply(value));
                codecC.encode(buffer, getterC.apply(value));
                codecD.encode(buffer, getterD.apply(value));
            }

            @Override
            public T decode(B buffer) {
                A a = codecA.decode(buffer);
                C c = codecC.decode(buffer);
                D d = codecD.decode(buffer);
                return constructor.apply(a, c, d);
            }
        };
    }

    interface TriFunction<A, B, C, R> {
        R apply(A a, B b, C c);
    }
}
