package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.display_link;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(DisplayLinkBlock.class)
public class DisplayLinkBlockMixin implements BlockSubLevelAssemblyListener {

    @SuppressWarnings("AddedMixinMembersNamePattern")
    @Override
    public void afterMove(final ServerWorld originLevel, final ServerWorld resultingLevel, final BlockState newState, final BlockPos oldPos, final BlockPos newPos) {
        if (originLevel.getBlockEntity(oldPos) instanceof DisplayLinkBlockEntity && resultingLevel.getBlockEntity(newPos) instanceof DisplayLinkBlockEntity) {
            final DisplayLinkBlockEntity be = (DisplayLinkBlockEntity) originLevel.getBlockEntity(oldPos);
            final DisplayLinkBlockEntity newBe = (DisplayLinkBlockEntity) resultingLevel.getBlockEntity(newPos);
            newBe.target(be.getTargetPosition());
        }
    }
}