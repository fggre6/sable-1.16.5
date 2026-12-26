package dev.ryanhcode.sable.physics.floating_block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ryanhcode.sable.network.StreamCodec;
import net.minecraft.network.PacketBuffer;

public class FloatingBlockMaterial {
    private final boolean preventSelfLift;
    private final boolean scaleWithPressure;
    private final boolean scaleWithGravity;
    private final double liftStrength;
    private final double transitionSpeed;
    private final double slowVerticalFriction;
    private final double fastVerticalFriction;
    private final double slowHorizontalFriction;
    private final double fastHorizontalFriction;

    public FloatingBlockMaterial(boolean preventSelfLift, boolean scaleWithPressure, boolean scaleWithGravity, double liftStrength, double transitionSpeed, double slowVerticalFriction, double fastVerticalFriction, double slowHorizontalFriction, double fastHorizontalFriction) {
        this.preventSelfLift = preventSelfLift;
        this.scaleWithPressure = scaleWithPressure;
        this.scaleWithGravity = scaleWithGravity;
        this.liftStrength = liftStrength;
        this.transitionSpeed = transitionSpeed;
        this.slowVerticalFriction = slowVerticalFriction;
        this.fastVerticalFriction = fastVerticalFriction;
        this.slowHorizontalFriction = slowHorizontalFriction;
        this.fastHorizontalFriction = fastHorizontalFriction;
    }

    public boolean preventSelfLift() { return this.preventSelfLift; }

    public boolean scaleWithPressure() { return this.scaleWithPressure; }

    public boolean scaleWithGravity() { return this.scaleWithGravity; }

    public double liftStrength() { return this.liftStrength; }

    public double transitionSpeed() { return this.transitionSpeed; }

    public double slowVerticalFriction() { return this.slowVerticalFriction; }

    public double fastVerticalFriction() { return this.fastVerticalFriction; }

    public double slowHorizontalFriction() { return this.slowHorizontalFriction; }

    public double fastHorizontalFriction() { return this.fastHorizontalFriction; }

    public static final Codec<FloatingBlockMaterial> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("prevent_self_lift", false).forGetter(FloatingBlockMaterial::preventSelfLift),
            Codec.BOOL.optionalFieldOf("scale_with_pressure", false).forGetter(FloatingBlockMaterial::scaleWithPressure),
            Codec.BOOL.optionalFieldOf("scale_friction_with_gravity", false).forGetter(FloatingBlockMaterial::scaleWithGravity),
            Codec.DOUBLE.fieldOf("lift_strength").forGetter(FloatingBlockMaterial::liftStrength),
            Codec.DOUBLE.optionalFieldOf("transition_speed", 0.0d).forGetter(FloatingBlockMaterial::transitionSpeed),
            Codec.DOUBLE.optionalFieldOf("slow_vertical_friction", 0.0d).forGetter(FloatingBlockMaterial::slowVerticalFriction),
            Codec.DOUBLE.optionalFieldOf("fast_vertical_friction", 0.0d).forGetter(FloatingBlockMaterial::fastVerticalFriction),
            Codec.DOUBLE.optionalFieldOf("slow_horizontal_friction", 0.0d).forGetter(FloatingBlockMaterial::slowHorizontalFriction),
            Codec.DOUBLE.optionalFieldOf("fast_horizontal_friction", 0.0d).forGetter(FloatingBlockMaterial::fastHorizontalFriction)
    ).apply(instance, FloatingBlockMaterial::new));

    /**
     * 1.16.5: net.minecraft.network.StreamCodec and ByteBufCodecs.fromCodec do not exist.
     * Uses the local shim {@link dev.ryanhcode.sable.network.StreamCodec} with explicit
     * PacketBuffer field serialization.
     */
    public static final StreamCodec<PacketBuffer, FloatingBlockMaterial> STREAM_CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeBoolean(value.preventSelfLift);
                buf.writeBoolean(value.scaleWithPressure);
                buf.writeBoolean(value.scaleWithGravity);
                buf.writeDouble(value.liftStrength);
                buf.writeDouble(value.transitionSpeed);
                buf.writeDouble(value.slowVerticalFriction);
                buf.writeDouble(value.fastVerticalFriction);
                buf.writeDouble(value.slowHorizontalFriction);
                buf.writeDouble(value.fastHorizontalFriction);
            },
            buf -> new FloatingBlockMaterial(
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble()
            )
    );
}