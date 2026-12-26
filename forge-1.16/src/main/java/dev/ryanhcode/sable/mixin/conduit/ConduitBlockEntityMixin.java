package dev.ryanhcode.sable.mixin.conduit;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.world.World;
import net.minecraft.tileentity.ConduitTileEntity;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ConduitTileEntity.class)
public class ConduitBlockEntityMixin {
    @Redirect(method = "applyEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/BlockPos;closerThan(Lnet/minecraft/util/math/vector/Vector3i;D)Z"))
    private static boolean sable$closerThan(final BlockPos conduitPos, final Vector3i playerBlockPos, final double radius, @Local(argsOnly = true) final World level) {
        return Sable.HELPER.distanceSquaredWithSubLevels(level, Vector3d.atCenterOf(conduitPos), Vector3d.atCenterOf(playerBlockPos)) < radius*radius;
    }
}