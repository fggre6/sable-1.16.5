package dev.ryanhcode.sable.mixin.block_placement;


import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemUseContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fixes the rotation of block placement to take into account orientation
 */
@Mixin(ItemUseContext.class)
public abstract class UseOnContextMixin {

    @Shadow(aliases = {"field_196006_g"})
    @Final
    private World level;
    @Shadow(aliases = {"field_196001_b"})
    @Final
    @Nullable
    private PlayerEntity player;

    @Shadow(aliases = {"func_195995_a"})
    public abstract BlockPos getClickedPos();

    @Inject(method = "getHorizontalDirection", at = @At("HEAD"), cancellable = true)
    private void sable$getHorizontalDirection(final CallbackInfoReturnable<Direction> cir) {
        if (this.player == null) return;

        final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(this.level, this.getClickedPos());

        if (subLevel != null) {
            SubLevelHelper.pushEntityLocal(subLevel, this.player);
            final Direction dir = this.player.getDirection();
            SubLevelHelper.popEntityLocal(subLevel, this.player);
            cir.setReturnValue(dir);
        }
    }

    @Inject(method = "getRotation", at = @At("HEAD"), cancellable = true)
    private void sable$getRotation(final CallbackInfoReturnable<Float> cir) {
        if (this.player == null) return;

        final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(this.level, this.getClickedPos());

        if (subLevel != null) {
            SubLevelHelper.pushEntityLocal(subLevel, this.player);
            final float yRot = this.player.yRot;
            SubLevelHelper.popEntityLocal(subLevel, this.player);
            cir.setReturnValue(yRot);
        }
    }

}