package dev.ryanhcode.sable.neoforge.event;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.World;
import net.neoforged.bus.api.Event;

/**
 * Fired when Sable has finished initialization for a level and its sub-level container is ready to use.
 */
public class ForgeSableSubLevelContainerReadyEvent extends Event {
    private final World level;
    private final SubLevelContainer container;

    public ForgeSableSubLevelContainerReadyEvent(final World level, final SubLevelContainer container) {
        this.level = level;
        this.container = container;
    }

    public World getLevel() {
        return this.level;
    }

    public SubLevelContainer getContainer() {
        return this.container;
    }
}