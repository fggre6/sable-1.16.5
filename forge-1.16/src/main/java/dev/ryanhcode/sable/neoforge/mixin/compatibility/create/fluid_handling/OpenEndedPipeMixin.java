package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.fluid_handling;

import com.simibubi.create.content.fluids.OpenEndedPipe;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OpenEndedPipe.class)
public abstract class OpenEndedPipeMixin {
    @Shadow
    private BlockPos outputPos;

    @Shadow
    private World world;

    @Shadow
    public abstract BlockPos getPos();

    @Unique
    private BlockPos sable$plotOutputPos;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void sable$saveCurrentPos(final BlockFace face, final CallbackInfo ci) {
        this.sable$plotOutputPos = this.outputPos;
    }

    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/World;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState sable$getBlockstateInclSublevels(final World level, final BlockPos pos) {
        this.outputPos = this.sable$plotOutputPos;

        final ActiveSableCompanion helper = Sable.HELPER;
        final Vector3d checkPos = Vector3d.atCenterOf(this.sable$plotOutputPos);
        BlockState gatheredState = helper.runIncludingSubLevels(level, checkPos, true, helper.getContaining(level, checkPos), this::sable$gatherState);
        if (gatheredState == null) {
            this.outputPos = this.sable$plotOutputPos;
            gatheredState = level.getBlockState(this.sable$plotOutputPos);
        }

        return gatheredState;
    }

    @Unique
    private BlockState sable$gatherState(final SubLevel level, final BlockPos b) {
        final BlockState checkedState = this.world.getBlockState(b);
        if (!checkedState.isAir()) {
            this.outputPos = b;
            return checkedState;
        }

        return null;
    }

    @Redirect(method = "provideFluidToSpace",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/World;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z", ordinal = 1))
    private boolean sable$preventInWorldPlace(final World instance, final BlockPos pPos, final BlockState pNesubleveltate, final int pFlags) {
        return instance.setBlock(this.sable$plotOutputPos, pNesubleveltate, 3);
    }

}