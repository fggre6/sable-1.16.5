package dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public interface EntityStickExtension {

    void sable$plotLerpTo(Vector3d pos, int lerpSteps);

    void sable$setPlotPosition(@Nullable Vector3d position);

    @Nullable Vector3d sable$getPlotPosition();

}