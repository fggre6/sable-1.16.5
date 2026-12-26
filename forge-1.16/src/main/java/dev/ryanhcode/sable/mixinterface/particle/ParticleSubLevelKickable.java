package dev.ryanhcode.sable.mixinterface.particle;

import org.joml.Vector3dc;

/**
 * Self-contained stand-in for {@code dev.ryanhcode.sable.api.particle.ParticleSubLevelKickable},
 * which is excluded from the 1.16.5 Forge build. Kept inside the allowed
 * {@code mixinterface/particle} package so the particle mixins compile without
 * depending on excluded API classes.
 */
public interface ParticleSubLevelKickable {

    Vector3dc UP = new org.joml.Vector3d(0.0, 1.0, 0.0);

    default boolean sable$shouldCareAboutIntersectingSubLevels() {
        return true;
    }

    boolean sable$shouldKickFromTracking();

    boolean sable$shouldCollideWithTrackingSubLevel();

    default Vector3dc sable$getUpDirection() {
        return UP;
    }
}
