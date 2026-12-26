package dev.ryanhcode.sable.mixinterface.plot;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;

/**
 * Internal API extension. Use {@link SubLevelContainer#getContainer(World)}
 */
@ApiStatus.Internal
public interface SubLevelContainerHolder {

    SubLevelContainer sable$getPlotContainer();

}