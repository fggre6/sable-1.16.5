package dev.ryanhcode.sable.physics.config.dimension_physics;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.resources.IResourceManager;
import net.minecraft.client.resources.JsonReloadListener;
import net.minecraft.profiler.IProfiler;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3fc;

import java.util.HashMap;
import java.util.Map;

public class DimensionPhysicsData {
    static final Map<RegistryKey<World>, DimensionPhysics> DIMENSION_PHYSICS_DATA = new HashMap<>();
    static final Map<RegistryKey<World>, DimensionPhysics> DEFAULT_DIMENSION_PHYSICS_DATA = new HashMap<>();

    public static DimensionPhysics of(final World level) {
        final DimensionPhysics dimensionPhysics = DIMENSION_PHYSICS_DATA.get(level.dimension());
        if (dimensionPhysics == null) {
            return getDefault(level);
        }

        return dimensionPhysics;
    }

    public static DimensionPhysics getDefault(final World level) {
        DimensionPhysics dimensionPhysics = DEFAULT_DIMENSION_PHYSICS_DATA.get(level.dimension());

        if (dimensionPhysics == null) {
            dimensionPhysics = DimensionPhysics.createDefault(level);
            DEFAULT_DIMENSION_PHYSICS_DATA.put(level.dimension(), dimensionPhysics);
        }

        return dimensionPhysics;
    }

    public static Vector3d getGravity(final World level) {
        return getGravity(level, JOMLConversion.ZERO);
    }

    public static Vector3d getGravity(final World level, final Vector3dc pos) {
        return getGravity(level, pos, new Vector3d());
    }

    public static Vector3d getGravity(final World level, final Vector3dc pos, final Vector3d dest) {
        final DimensionPhysics physics = DimensionPhysicsData.of(level);
        final DimensionPhysics defaultPhysics = getDefault(level);

        final Vector3fc gravity = physics.baseGravity().orElseGet(defaultPhysics.baseGravity()::get);
        return dest.set(gravity);
    }

    public static double getAirPressure(final World level, final Vector3dc pos) {
        final DimensionPhysics physics = DimensionPhysicsData.of(level);
        final DimensionPhysics defaultPhysics = getDefault(level);

        final double pressure = physics.basePressure().orElseGet(defaultPhysics.basePressure()::get);
        final BezierResourceFunction curve = physics.pressureFunction().orElseGet(defaultPhysics.pressureFunction()::get);

        return pressure * curve.evaluateFunction(pos.y());
    }

    public static Vector3fc getMagneticNorth(final World level) {
        final DimensionPhysics physics = DimensionPhysicsData.of(level);
        final DimensionPhysics defaultPhysics = getDefault(level);

        return physics.magneticNorth().orElseGet(defaultPhysics.magneticNorth()::get);
    }

    public static double getUniversalDrag(final ServerWorld level) {
        final DimensionPhysics physics = DimensionPhysicsData.of(level);
        final DimensionPhysics defaultPhysics = getDefault(level);

        return physics.universalDrag().orElseGet(defaultPhysics.universalDrag()::get);
    }

    public static class ReloadListener extends JsonReloadListener {

        private static final Gson GSON = new Gson();
        public static final ReloadListener INSTANCE = new ReloadListener();

        public static final String NAME = "dimension_physics";
        public static final ResourceLocation ID = Sable.sablePath(NAME);

        public ReloadListener() {
            super(ReloadListener.GSON, NAME);
        }

        public static void addKeyWithPriority(final Map<RegistryKey<World>, DimensionPhysics> data, final RegistryKey<World> key, final DimensionPhysics newProperties) {
            final DimensionPhysics existing = data.get(key);

            if (existing != null) {
                if (newProperties.priority() > existing.priority()) {
                    data.put(key, newProperties);
                }
            } else {
                data.put(key, newProperties);
            }
        }

        @Override
        protected void apply(final Map<ResourceLocation, JsonElement> map, final IResourceManager resourceManager, final IProfiler profiler) {
            DIMENSION_PHYSICS_DATA.clear();

            for (final Map.Entry<ResourceLocation, JsonElement> entry : map.entrySet()) {
                try {
                    final DataResult<DimensionPhysics> dataResult = DimensionPhysics.CODEC.parse(JsonOps.INSTANCE, entry.getValue());

                    if (dataResult.error().isPresent()) {
                        Sable.LOGGER.error(String.valueOf(dataResult.error().get()));
                    }

                    final DimensionPhysics dimensionPhysics = dataResult.result().get();
                    final RegistryKey<World> dimension = RegistryKey.create(Registry.DIMENSION_REGISTRY, dimensionPhysics.dimension());

                    addKeyWithPriority(DIMENSION_PHYSICS_DATA, dimension, dimensionPhysics);
                } catch (final Exception e) {
                    Sable.LOGGER.error("Error while loading dimension data \"{}\" : {} ", entry.getKey(), e.getMessage());
                }
            }
        }
    }
}
