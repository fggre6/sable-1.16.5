package dev.ryanhcode.sable.physics.callback;

import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.block_properties.BlockStateExtension;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.IceBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public class FragileBlockCallback implements BlockSubLevelCollisionCallback {

    public static final FragileBlockCallback INSTANCE = new FragileBlockCallback();

    protected FragileBlockCallback() {}

    public double getTriggerVelocity() {
        return 4.0;
    }

    @Override
    public BlockSubLevelCollisionCallback.CollisionResult sable$onCollision(final BlockPos pos, @Nullable final BlockPos otherHitBlockPos, final Vector3d pos1, final double impactVelocity) {
        final double triggerVelocity = this.getTriggerVelocity();

        if (impactVelocity * impactVelocity < triggerVelocity * triggerVelocity) {
            return CollisionResult.NONE;
        }

        return CollisionResult.NONE;
    }

    public boolean shouldTriggerFor(final BlockState state) {
        return ((BlockStateExtension) state).sable$getProperty(PhysicsBlockPropertyTypes.FRAGILE.get());
    }

    public CollisionResult onHit(final ServerWorld level, final BlockPos pos, final BlockState state, final Vector3d hitPos) {
        level.destroyBlock(pos, true);

        return new CollisionResult(JOMLConversion.ZERO, true);
    }
}