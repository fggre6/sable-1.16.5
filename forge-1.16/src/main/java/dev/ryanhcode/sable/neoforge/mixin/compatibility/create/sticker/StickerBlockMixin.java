package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.sticker;

import com.simibubi.create.content.contraptions.chassis.StickerBlock;
import dev.ryanhcode.sable.api.block.BlockSubLevelAssemblyListener;
import dev.ryanhcode.sable.neoforge.mixinterface.compatibility.create.StickerBlockEntityExtension;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(StickerBlock.class)
public class StickerBlockMixin implements BlockSubLevelAssemblyListener {

    @SuppressWarnings("AddedMixinMembersNamePattern")
    @Override
    public void afterMove(final ServerWorld originLevel, final ServerWorld resultingLevel, final BlockState newState, final BlockPos oldPos, final BlockPos newPos) {
        if (originLevel.getBlockEntity(oldPos) instanceof StickerBlockEntityExtension) {
            final StickerBlockEntityExtension extension = (StickerBlockEntityExtension) originLevel.getBlockEntity(oldPos);
            extension.sable$removeConstraint();
        }
        if (resultingLevel.getBlockEntity(newPos) instanceof StickerBlockEntityExtension) {
            final StickerBlockEntityExtension extension = (StickerBlockEntityExtension) resultingLevel.getBlockEntity(newPos);
            extension.sable$removeConstraint();
        }
    }
}