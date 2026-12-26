package dev.ryanhcode.sable.neoforge.physics.callback;

import com.simibubi.create.content.equipment.bell.AbstractBellBlock;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.neoforge.mixin.compatibility.create.impact.AbstractBellBlockAccessor;
import dev.ryanhcode.sable.physics.callback.FragileBlockCallback;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BlockState;
import net.minecraft.state.properties.BellAttachType;
import net.minecraft.util.math.vector.Vector3d;
public class AbstractBellBlockCallback extends FragileBlockCallback {
    public static final AbstractBellBlockCallback INSTANCE = new AbstractBellBlockCallback();

    public AbstractBellBlockCallback() {}

    @Override
    public boolean shouldTriggerFor(final BlockState state) {
        return state.getBlock() instanceof AbstractBellBlock<?>;
    }

    @Override
    public CollisionResult onHit(final ServerWorld level, final BlockPos pos, final BlockState state, final org.joml.Vector3d hitPos) {
        final org.joml.Vector3d hitDir = pos.getCenter().subtract(hitPos.x, hitPos.y, hitPos.z);
        final Direction facing = state.getValue(AbstractBellBlock.FACING);
        final BellAttachType attachment = state.getValue(AbstractBellBlock.ATTACHMENT);

        int xMul = Math.abs(facing.getStepX());
        int zMul = Math.abs(facing.getStepZ());

        if (attachment == BellAttachType.CEILING) {
            xMul = 1;
            zMul = 1;
        }

        final Direction ringDir = Direction.getNearest(hitDir.x * xMul, 0.0, hitDir.z * zMul)
                .getOpposite();
        final AbstractBellBlock block = (AbstractBellBlock) state.getBlock();

        if (block.canRingFrom(state, ringDir, 0.0)) {
            ((AbstractBellBlockAccessor) block).invokeRing(level, pos, ringDir, null);
        }

        return new CollisionResult(JOMLConversion.ZERO, false);
    }
}