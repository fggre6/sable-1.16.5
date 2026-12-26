package dev.ryanhcode.sable.mixin.entity.entity_kicking;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.function.Supplier;

@Mixin(Block.class)
public abstract class BlockMixin {

    @Shadow
    private static void popResource(final World arg, final Supplier<ItemEntity> supplier, final ItemStack arg2) {
    }

    @Inject(method = "popResource(Lnet/minecraft/world/level/World;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;popResource(Lnet/minecraft/world/level/World;Ljava/util/function/Supplier;Lnet/minecraft/world/item/ItemStack;)V", shift = At.Shift.BEFORE), locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true)
    private static void sable$popResourceFromFace(final World level, final BlockPos blockPos, final ItemStack itemStack, final CallbackInfo ci, final double yOffset, final double x, final double y, final double z) {
        final SubLevel subLevel = Sable.HELPER.getContaining(level, blockPos);

        if (subLevel != null) {
            popResource(level, () -> {
                final ItemEntity itemEntity = new ItemEntity(level, x, y, z, itemStack);

                Vector3d deltaMovement = itemEntity.getDeltaMovement();

                deltaMovement = subLevel.logicalPose().transformNormalInverse(deltaMovement);

                itemEntity.setDeltaMovement(deltaMovement);

                return itemEntity;
            }, itemStack);

            ci.cancel();
        }
    }

}