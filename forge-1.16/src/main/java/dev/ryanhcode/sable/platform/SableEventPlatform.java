package dev.ryanhcode.sable.platform;

/**
 * Stub implementation for Forge 1.16.5
 * This is a simplified version that provides empty implementations
 */
public interface SableEventPlatform {
    SableEventPlatform INSTANCE = new SableEventPlatform() {
        @Override
        public void onSubLevelContainerReady(Object event) {
            // Stub implementation - does nothing
        }

        @Override
        public void onPhysicsTick(Object event) {
            // Stub implementation - does nothing
        }

        @Override
        public void onPostPhysicsTick(Object event) {
            // Stub implementation - does nothing
        }
    };

    /**
     * Registers a listener for when Sable has finished initialization for a level
     */
    void onSubLevelContainerReady(final Object event);

    /**
     * Registers a listener for physics tick events
     */
    void onPhysicsTick(final Object event);

    /**
     * Registers a listener for post physics tick events
     */
    void onPostPhysicsTick(final Object event);
}