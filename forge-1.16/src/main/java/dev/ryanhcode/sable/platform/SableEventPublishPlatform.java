package dev.ryanhcode.sable.platform;

import dev.ryanhcode.sable.api.event.SableSubLevelContainerReadyEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Platform responsible for publishing sable events.
 * Simplified for 1.16.5 - only includes SubLevelContainerReady event.
 */
@ApiStatus.Internal
public interface SableEventPublishPlatform extends SableSubLevelContainerReadyEvent {
    SableEventPublishPlatform INSTANCE = SablePlatformUtil.load(SableEventPublishPlatform.class);
}