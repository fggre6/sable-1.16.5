package dev.ryanhcode.sable.mixinterface;

import net.minecraft.util.math.vector.Vector3d;import org.jetbrains.annotations.Nullable;

public interface BlockEntityRenderDispatcherExtension {
    void sable$setCameraPosition(@Nullable Vector3d pos);
}