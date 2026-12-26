package dev.ryanhcode.sable.mixin.punching;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerController;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockRayTraceResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerController.class)
public class MultiPlayerGameModeMixin {
    @Shadow(remap = false)
    @Final
    private Minecraft field_78776_a; // minecraft

    @Inject(method = "startDestroyBlock", at = @At("HEAD"))
    private void onBlockBreakStart(final BlockPos blockPos, final Direction direction, final CallbackInfoReturnable<Boolean> cir) {
        assert this.field_78776_a.player != null;

        if (this.field_78776_a.hitResult instanceof BlockRayTraceResult) {
            final BlockRayTraceResult blockHitResult = (BlockRayTraceResult) this.field_78776_a.hitResult;
            // ClientSubLevelPunchHelper.clientTryPunch(blockHitResult, this.field_78776_a.level, true);
        }
    }

}
