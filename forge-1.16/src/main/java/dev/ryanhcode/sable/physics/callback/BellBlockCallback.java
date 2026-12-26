package dev.ryanhcode.sable.physics.callback;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BellBlock;
import net.minecraft.block.BlockState;
import net.minecraft.state.properties.BellAttachment;
import net.minecraft.util.math.vector.Vector3d;
public class BellBlockCallback extends FragileBlockCallback {
    public static final BellBlockCallback INSTANCE = new BellBlockCallback();

    public BellBlockCallback() {}

    @Override
    public boolean shouldTriggerFor(final BlockState state) {
        return state.getBlock() instanceof BellBlock;
    }

    @Override
    public CollisionResult onHit(final ServerWorld level, final BlockPos pos, final BlockState state, final org.joml.Vector3d hitPos) {
        final Vector3d center = Vector3d.atCenterOf(pos);
        final Vector3d hitDir = center.subtract(hitPos.x, hitPos.y, hitPos.z);
        final Direction facing = state.getValue(BellBlock.FACING);
        final BellAttachment attachment = state.getValue(BellBlock.ATTACHMENT);

        int xMul = Math.abs(facing.getStepX());
        int zMul = Math.abs(facing.getStepZ());

        if (attachment == BellAttachment.CEILING) {
            xMul = 1;
            zMul = 1;
        }

        final Direction direction = Direction.getNearest(hitDir.x * xMul, 0.0, hitDir.z * zMul);
        ((BellBlock) state.getBlock()).attemptToRing(level, pos, direction.getOpposite());

        return new CollisionResult(JOMLConversion.ZERO, false);
    }
}