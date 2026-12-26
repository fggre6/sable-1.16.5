package dev.ryanhcode.sable.mixin.plot;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.SableCommonEvents;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Chunk.class)
public class LevelChunkMixin {

    @Shadow(remap = false)
    @Final
    private World field_76637_e; // level

    @Unique
    private BlockPos sable$blockSet = null;

    @Inject(method = "setBlockState", at = @At("HEAD"))
    private void sable$preSetBlockState(final BlockPos pPos, final BlockState pState, final boolean pIsMoving,
                                        final CallbackInfoReturnable<BlockState> cir) {
        this.sable$blockSet = pPos;
    }

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void sable$postSetBlockState(final BlockPos pPos, final BlockState pState, final boolean pIsMoving,
                                         final CallbackInfoReturnable<BlockState> cir) {
        if (this.sable$blockSet != null) {
            final SubLevelContainer container = SubLevelContainer.getContainer(this.field_76637_e);
            if (container != null) {
                final LevelPlot plot = container.getPlot(new net.minecraft.util.math.ChunkPos(this.sable$blockSet));
                if (plot != null) {
                    final SubLevel subLevel = plot.getSubLevel();
                    if (subLevel != null) {
                        // onBlockChange is currently commented out in LevelPlot
                        // plot.onBlockChange(this.sable$blockSet, pState);
                    }
                }
            }
        }
        this.sable$blockSet = null;
    }

    @WrapOperation(method = "setBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/ChunkSection;setBlockState(IIILnet/minecraft/block/BlockState;)Lnet/minecraft/block/BlockState;"))
    private BlockState sable$setBlockState(final ChunkSection instance, int pX, int pY, int pZ, final BlockState newState, final Operation<BlockState> original) {
        final BlockState oldState = original.call(instance, pX, pY, pZ, newState);

        if (this.field_76637_e instanceof ServerWorld && oldState != newState) {
            ServerWorld serverLevel = (ServerWorld) this.field_76637_e;
            if (this.sable$blockSet != null) {
                pX = this.sable$blockSet.getX();
                pY = this.sable$blockSet.getY();
                pZ = this.sable$blockSet.getZ();

                SableCommonEvents.handleBlockChange(serverLevel, (Chunk) (Object) this, pX, pY, pZ, oldState, newState);
            }
        }

        return oldState;
    }


}
