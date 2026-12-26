package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SableAssemblyPlatform;
import net.minecraft.world.World;

public class SableAssemblyPlatformImpl implements SableAssemblyPlatform {

    @Override
    public void setIgnoreOnPlace(final World level, final boolean ignore) {
        level.captureBlockSnapshots = ignore;
    }
}
