package dev.ryanhcode.sable.physics.config.dimension_physics;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class DimensionPhysics {
    public static final Vector3f DEFAULT_GRAVITY = new Vector3f(0.0f, -11.0f, 0.0f);
    public static final Vector3f DEFAULT_MAGNETIC_NORTH = new Vector3f(0, 0, 0);
    public static final double DEFAULT_PRESSURE = 1.0;
    private static final float DEFAULT_UNIVERSAL_DRAG = 0.09f;

    private final ResourceLocation dimension;
    private final int priority;
    private final Optional<Float> universalDrag;
    private final Optional<Vector3f> baseGravity;
    private final Optional<Double> basePressure;
    private final Optional<BezierResourceFunction> pressureFunction;
    private final Optional<Vector3f> magneticNorth;
    private final boolean ignoreChunks;

    private static final Codec<Vector3f> VECTOR3F_CODEC = Codec.FLOAT.listOf().comapFlatMap(
            list -> list.size() == 3 ? DataResult.success(new Vector3f(list.get(0), list.get(1), list.get(2))) : DataResult.error("Need 3 floats for Vector3f"),
            vec -> ImmutableList.of(vec.x(), vec.y(), vec.z())
    );

    public static final Codec<DimensionPhysics> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("dimension").forGetter(DimensionPhysics::dimension),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("priority", 1000).forGetter(DimensionPhysics::priority),
            Codec.FLOAT.optionalFieldOf("universal_drag").forGetter(DimensionPhysics::universalDrag),
            VECTOR3F_CODEC.optionalFieldOf("base_gravity").forGetter(DimensionPhysics::baseGravity),
            Codec.DOUBLE.optionalFieldOf("base_pressure").forGetter(DimensionPhysics::basePressure),
            BezierResourceFunction.CODEC.optionalFieldOf("pressure_function").forGetter(DimensionPhysics::pressureFunction),
            VECTOR3F_CODEC.optionalFieldOf("magnetic_north").forGetter(DimensionPhysics::magneticNorth),
            Codec.BOOL.optionalFieldOf("ignore_chunks", false).forGetter(DimensionPhysics::ignoreChunks)
    ).apply(instance, DimensionPhysics::new));

    public DimensionPhysics(ResourceLocation dimension, int priority, Optional<Float> universalDrag,
                            Optional<Vector3f> baseGravity, Optional<Double> basePressure,
                            Optional<BezierResourceFunction> pressureFunction, Optional<Vector3f> magneticNorth,
                            boolean ignoreChunks) {
        this.dimension = dimension;
        this.priority = priority;
        this.universalDrag = universalDrag;
        this.baseGravity = baseGravity;
        this.basePressure = basePressure;
        this.pressureFunction = pressureFunction;
        this.magneticNorth = magneticNorth;
        this.ignoreChunks = ignoreChunks;
    }

    public ResourceLocation dimension() {
        return this.dimension;
    }

    public int priority() {
        return this.priority;
    }

    public Optional<Float> universalDrag() {
        return this.universalDrag;
    }

    public Optional<Vector3f> baseGravity() {
        return this.baseGravity;
    }

    public Optional<Double> basePressure() {
        return this.basePressure;
    }

    public Optional<BezierResourceFunction> pressureFunction() {
        return this.pressureFunction;
    }

    public Optional<Vector3f> magneticNorth() {
        return this.magneticNorth;
    }

    public boolean ignoreChunks() {
        return this.ignoreChunks;
    }

    public static DimensionPhysics createDefault(final World level) {
        // constructs a bezier air pressure curve approximating an exponential decay, centered around sea level
        // clamped to at most 1.5 pressure underground, and with a 40-meter smooth drop-off at the build limit
        final double seaLevel = level.getSeaLevel();

        double currentAltitude = 0;
        final double maxAltitude = currentAltitude + level.getMaxBuildHeight();

        final double baseSlope = -0.004;
        final double maxPressure = 1.5;
        final double maxStep = 200;

        final double smoothingAltitude = maxAltitude - 40;

        // clamps the bottom most point to have a pressure of 1.5 or less
        currentAltitude = Math.max(currentAltitude, Math.log(maxPressure) / baseSlope + seaLevel);

        final BezierResourceFunction pressureFunction = new BezierResourceFunction();

        while (true) {
            final double currentPressure = Math.exp(baseSlope * (currentAltitude - seaLevel));
            final double currentSlope = currentPressure * baseSlope;
            pressureFunction.addPoint(new BezierResourceFunction.BezierPoint(currentAltitude, currentPressure, currentSlope));

            if (currentAltitude < seaLevel && currentAltitude + maxStep >= seaLevel) {
                currentAltitude = seaLevel;
            } else if (currentAltitude < smoothingAltitude && currentAltitude + maxStep >= smoothingAltitude) {
                currentAltitude = smoothingAltitude;
            } else if (currentAltitude >= smoothingAltitude) {
                break;
            } else {
                currentAltitude += maxStep;
            }
        }

        final double smoothingPressure = pressureFunction.getPoints().get(pressureFunction.pointSize() - 1).value();
        final double finalSlope = -2 * smoothingPressure / (maxAltitude - smoothingAltitude);
        pressureFunction.addPoint(new BezierResourceFunction.BezierPoint(maxAltitude, 0, finalSlope));

        final Vector3f north = level.dimension().location().equals(World.OVERWORLD.location()) ? DEFAULT_MAGNETIC_NORTH : new Vector3f(0, 0, 0);

        return new DimensionPhysics(level.dimension().location(),
                0,
                Optional.of(DEFAULT_UNIVERSAL_DRAG),
                Optional.of(DEFAULT_GRAVITY),
                Optional.of(DEFAULT_PRESSURE),
                Optional.of(pressureFunction),
                Optional.of(north),
                false);
    }
}
