package dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels;

import org.joml.Vector3d;

public interface LivingEntityStickExtension extends EntityStickExtension {
    void sable$setupLerp();

    void sable$applyLerp();

    Vector3d sable$getLerpTarget();
}