package dev.ryanhcode.sable.mixin.entity.entity_kicking;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.block.Block;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Block.class)
public abstract class BlockMixin {

    /**
     * 1.16.5 adaptation: vanilla {@code Block#popResource(World, BlockPos, ItemStack)} has no
     * {@code Supplier<ItemEntity>} overload. Replicate the vanilla drop spawn and rotate the
     * item velocity into sub-level local space when the broken block lies inside a sub-level.
     */
    @Inject(method = "popResource(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/item/ItemStack;)V", at = @At("HEAD"), cancellable = true)
    private static void sable$popResourceFromFace(final World level, final BlockPos blockPos, final ItemStack itemStack, final CallbackInfo ci) {
        final SubLevelAccess subLevel = Sable.HELPER.getContaining(level, blockPos);
        if (subLevel == null) {
            return;
        }
        if (level.isClientSide || itemStack.isEmpty()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)
                || level.restoringBlockSnapshots) {
            return;
        }

        final double x = blockPos.getX() + 0.25D + level.random.nextFloat() * 0.5F;
        final double y = blockPos.getY() + 0.25D + level.random.nextFloat() * 0.5F;
        final double z = blockPos.getZ() + 0.25D + level.random.nextFloat() * 0.5F;

        final ItemEntity itemEntity = new ItemEntity(level, x, y, z, itemStack);
        final Vector3d deltaMovement = JOMLConversion.toMojang(
                subLevel.logicalPose().transformNormalInverse(JOMLConversion.toJOML(itemEntity.getDeltaMovement())));
        itemEntity.setDeltaMovement(deltaMovement);
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);

        ci.cancel();
    }

}
