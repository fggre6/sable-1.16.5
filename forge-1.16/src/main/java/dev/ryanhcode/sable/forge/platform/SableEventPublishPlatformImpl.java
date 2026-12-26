package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.platform.SableEventPublishPlatform;
import net.minecraft.world.World;

/**
 * Forge 1.16.5 implementation of SableEventPublishPlatform.
 * Simplified version - only handles SubLevelContainerReady event.
 */
public class SableEventPublishPlatformImpl implements SableEventPublishPlatform {

    @Override
    public void onSubLevelContainerReady(final World level, final SubLevelContainer container) {
        // No-op for now - event system can be extended later
    }
}
