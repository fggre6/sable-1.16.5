package dev.ryanhcode.sable.mixinterface;

import net.minecraft.util.math.vector.Vector3d;
public interface EntityExtension {
    void sable$setPosSuperRaw(Vector3d pos);

    Vector3d sable$vanillaCollide(Vector3d vec3);
}