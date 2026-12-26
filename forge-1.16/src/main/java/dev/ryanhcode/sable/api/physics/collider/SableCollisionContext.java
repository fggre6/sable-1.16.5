package dev.ryanhcode.sable.api.physics.collider;

import dev.ryanhcode.sable.physics.impl.SableCollisionContextImpl;
import net.minecraft.util.math.shapes.ISelectionContext;

/**
 * Context used for getting collision shapes for sable physics pipelines.
 */
public interface SableCollisionContext extends ISelectionContext {

    /**
     * @return The collision context to use for getting shapes
     */
    static SableCollisionContext get() {
        return SableCollisionContextImpl.INSTANCE;
    }
}