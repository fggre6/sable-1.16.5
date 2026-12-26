package dev.ryanhcode.sable.mixin.enchanting_table;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tileentity.EnchantingTableTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnchantingTableTileEntity.class)
public class EnchantingTableBlockEntityMixin {

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;getX()D"))
    private double sable$getPlayerX(final PlayerEntity instance) {
        final BlockPos blockPos = ((EnchantingTableTileEntity) (Object) this).getBlockPos();
        final Object subLevelAccess = Sable.HELPER.getContaining(instance.level, blockPos);

        if (subLevelAccess instanceof SubLevel) {
            final SubLevel subLevel = (SubLevel) subLevelAccess;
            return subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(instance.getEyePosition(1.0F))).x();
        }

        return instance.getX();
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;getZ()D"))
    private double sable$getPlayerZ(final PlayerEntity instance) {
        final BlockPos blockPos = ((EnchantingTableTileEntity) (Object) this).getBlockPos();
        final Object subLevelAccess = Sable.HELPER.getContaining(instance.level, blockPos);

        if (subLevelAccess instanceof SubLevel) {
            final SubLevel subLevel = (SubLevel) subLevelAccess;
            return subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(instance.getEyePosition(1.0F))).z();
        }

        return instance.getZ();
    }

}