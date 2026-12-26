package dev.ryanhcode.sable.physics.impl;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.shapes.EntitySelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class SubLevelEntityCollisionContext extends EntitySelectionContext {
    public SubLevelEntityCollisionContext(final Entity entity) {
        super(entity);
    }

    /**
     * For scaffolding logic
     */
    @Override
    public boolean isAbove(final VoxelShape voxelShape, final BlockPos blockPos, final boolean bl) {
        return false;
    }
}