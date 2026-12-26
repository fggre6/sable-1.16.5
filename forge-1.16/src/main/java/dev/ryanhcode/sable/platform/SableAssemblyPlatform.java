package dev.ryanhcode.sable.platform;

import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public interface SableAssemblyPlatform {
    SableAssemblyPlatform INSTANCE = SablePlatformUtil.load(SableAssemblyPlatform.class);

    void setIgnoreOnPlace(final World level, final boolean ignore);
}