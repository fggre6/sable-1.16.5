package dev.ryanhcode.sable.api.block;

import net.minecraft.util.Direction;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.NotNull;

public interface BlockSubLevelLiftProvider {

    /**
     * @param state The current blockstate of this lift provider
     * @return The normal of this lift provider
     */
    @NotNull
    Direction sable$getNormal(BlockState state);

    /**
     * Adjust {@link BlockSubLevelLiftProvider#sable$getDirectionlessDragScalar()} if this value is changed <br>
     * @return How effective this lift provider is at producing drag parallel to the normal.
     */
    default float sable$getParallelDragScalar() {
        return 0.75F;
    }

    /**
     * {@code parallelDragScalar = k1, liftScalar = k2 }<br>
     * Should be at minimum {@code (-k1 + sqrt(k1^2 + k2^2)) / 2} to prevent exponential velocity gain. <br>
     * @return How effective this lift provider is at producing directionless drag.
     */
    default float sable$getDirectionlessDragScalar() {
        return 0.06888202261f;
    }

    /**
     * Adjust {@link BlockSubLevelLiftProvider#sable$getDirectionlessDragScalar()} if this value is changed <br>
     * @return How effective this lift provider is at producing lift.
     */
    default float sable$getLiftScalar() {
        return 0.475f;
    }
}
