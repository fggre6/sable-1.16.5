package dev.ryanhcode.sable.api.physics;

import net.minecraft.world.server.ServerWorld;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Iterator;
import java.util.ServiceLoader;

public interface PhysicsPipelineProvider {

    @Retention(RetentionPolicy.RUNTIME)
    @interface LoadPriority {
        int value() default 1000;
    }

    PhysicsPipelineProvider INSTANCE = loadInstance();

    @NotNull
    @Contract(value = "_ -> new", pure = true)
    PhysicsPipeline createPipeline(@NotNull final ServerWorld level);

    static PhysicsPipelineProvider loadInstance() {
        ServiceLoader<PhysicsPipelineProvider> loader = ServiceLoader.load(PhysicsPipelineProvider.class);
        PhysicsPipelineProvider bestProvider = null;
        int bestPriority = -1;

        Iterator<PhysicsPipelineProvider> iterator = loader.iterator();
        while (iterator.hasNext()) {
            PhysicsPipelineProvider provider = iterator.next();
            LoadPriority annotation = provider.getClass().getAnnotation(LoadPriority.class);
            int priority = annotation != null ? annotation.value() : 1000;

            if (priority > bestPriority) {
                bestPriority = priority;
                bestProvider = provider;
            }
        }

        if (bestProvider == null) {
            throw new RuntimeException("Failed to find any physics pipeline providers");
        }

        return bestProvider;
    }
}
