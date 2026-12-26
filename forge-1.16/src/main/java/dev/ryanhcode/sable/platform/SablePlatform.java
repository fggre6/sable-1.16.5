package dev.ryanhcode.sable.platform;

import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

@ApiStatus.Internal
public interface SablePlatform {
    SablePlatform INSTANCE = SablePlatformUtil.load(SablePlatform.class);

    /**
     * Checks if the specified level is a wrapped level from Create.
     *
     * @param level The level to check
     * @return If the level is wrapped
     */
    boolean isWrappedLevel(@Nullable final World level);

    boolean isBlockstateLadder(BlockState state, World level, BlockPos pos, LivingEntity entity);
}