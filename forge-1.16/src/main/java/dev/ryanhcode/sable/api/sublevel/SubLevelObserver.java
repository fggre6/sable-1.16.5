package dev.ryanhcode.sable.api.sublevel;

import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;

public interface SubLevelObserver {

    default void onSubLevelAdded(final SubLevel subLevel) {
    }

    default void onSubLevelRemoved(final SubLevel subLevel) {
    }

    default void onSubLevelRemoved(final SubLevel subLevel, final SubLevelRemovalReason reason) {
        this.onSubLevelRemoved(subLevel);
    }

    default void tick(final SubLevelContainer subLevels) {
    }
}
