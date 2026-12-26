package dev.ryanhcode.sable.physics.callback;

import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.TNTBlock;
import net.minecraft.block.BlockState;
import org.joml.Vector3d;

public class ExplosiveBlockCallback extends FragileBlockCallback {
    public static final ExplosiveBlockCallback INSTANCE = new ExplosiveBlockCallback();

    public ExplosiveBlockCallback() {}

    @Override
    public boolean shouldTriggerFor(final BlockState state) {
        return state.getBlock() instanceof TNTBlock;
    }

    @Override
    public double getTriggerVelocity() {
        return 5.0;
    }

    @Override
    public CollisionResult onHit(final ServerWorld level, final BlockPos pos, final BlockState state, final Vector3d hitPos) {
        final TNTEntity tntEntity = new TNTEntity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, null);
        tntEntity.setFuse(4);
        level.addFreshEntity(tntEntity);

        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
        return new CollisionResult(JOMLConversion.ZERO, true);
    }
}