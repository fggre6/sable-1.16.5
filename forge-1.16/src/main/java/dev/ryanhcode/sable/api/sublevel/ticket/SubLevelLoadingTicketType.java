package dev.ryanhcode.sable.api.sublevel.ticket;

import com.mojang.serialization.Codec;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class SubLevelLoadingTicketType<T> {
    private final ResourceLocation name;
    private final Codec<T> codec;

    public SubLevelLoadingTicketType(ResourceLocation name, Codec<T> codec) {
        this.name = name;
        this.codec = codec;
    }

    public ResourceLocation name() { return this.name; }

    public Codec<T> codec() { return this.codec; }

    private static final Map<ResourceLocation, SubLevelLoadingTicketType<?>> REGISTRY = new HashMap<>();

    // 1.16.5: Unit.CODEC not available, use Unit.INSTANCE with a custom codec
    public static final SubLevelLoadingTicketType<net.minecraft.util.Unit> COMMAND_FORCED = create(
            Sable.sablePath("command_forced"),
            Codec.unit(net.minecraft.util.Unit.INSTANCE)
    );

    public static <T> SubLevelLoadingTicketType<T> create(final ResourceLocation name, final Codec<T> codec) {
        final SubLevelLoadingTicketType<T> type = new SubLevelLoadingTicketType<>(name, codec);
        REGISTRY.put(name, type);
        return type;
    }

    public static @Nullable SubLevelLoadingTicketType<?> byName(final ResourceLocation name) {
        return REGISTRY.get(name);
    }

    @Override
    public @NotNull String toString() {
        return "SubLevelTicketType{" + "name=" + this.name + "}";
    }
}