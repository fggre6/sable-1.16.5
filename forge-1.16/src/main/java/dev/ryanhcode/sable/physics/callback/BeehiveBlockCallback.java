package dev.ryanhcode.sable.physics.callback;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;
public class BeehiveBlockCallback extends FragileBlockCallback {
    public static final BeehiveBlockCallback INSTANCE = new BeehiveBlockCallback();

    public BeehiveBlockCallback() {}

    @Override
    public boolean shouldTriggerFor(final BlockState state) {
        return state.getBlock() instanceof BeehiveBlock;
    }

    @Override
    public double getTriggerVelocity() {
        return 9.0;
    }

    @Override
    public CollisionResult onHit(final ServerWorld level, final BlockPos pos, final BlockState state, final org.joml.Vector3d hitPos) {
        level.destroyBlock(pos, true);
        return new CollisionResult(JOMLConversion.ZERO, false);
    }
}