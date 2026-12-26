package dev.ryanhcode.sable.forge.platform;

import dev.ryanhcode.sable.platform.SablePlatform;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Forge 1.16.5 implementation of SablePlatform.
 */
public class SablePlatformImpl implements SablePlatform {

    @Override
    public boolean isWrappedLevel(@Nullable final World level) {
        return false;
    }

    @Override
    public boolean isBlockstateLadder(final BlockState state, final World level, final BlockPos pos, final LivingEntity entity) {
        return false;
    }
}
