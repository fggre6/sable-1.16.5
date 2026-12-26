package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.lectern_controller;

import com.simibubi.create.content.redstone.link.controller.LecternControllerBlock;
import com.simibubi.create.content.redstone.link.controller.LecternControllerBlockEntity;
import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.LecternControllerBlockEntityExtension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LecternControllerBlock.class)
public class LecternControllerBlockMixin implements BlockSubLevelAssemblyListener {

    @Override
    public void afterMove(final ServerWorld originLevel, final ServerWorld resultingLevel, final BlockState newState, final BlockPos oldPos, final BlockPos newPos) {
        if (originLevel.getBlockEntity(oldPos) instanceof LecternControllerBlockEntity) {
            final LecternControllerBlockEntity be = (LecternControllerBlockEntity) originLevel.getBlockEntity(oldPos);
            ((LecternControllerBlockEntityExtension) be).sable$setNoDrop();
        }
    }
}