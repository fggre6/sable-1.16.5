package dev.ryanhcode.sable.mixin.portal;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.world.border.WorldBorder;
import net.minecraft.util.math.vector.Vector3d;import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NetherPortalBlock.class)
public class NetherPortalBlockMixin {

    @Redirect(method = "getPortalDestination", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;clampToBounds(DDD)Lnet/minecraft/core/BlockPos;"))
    private BlockPos sable$getPortalDestination(final WorldBorder instance,
                                                final double x,
                                                final double y,
                                                final double z,
                                                @Local(argsOnly = true) final Entity entity,
                                                @Local(ordinal = 0) final double multiplier) {
        final Vector3d position = new Vector3d(entity.getX(), entity.getY(), entity.getZ());

        final Vector3d globalPos = Sable.HELPER.projectOutOfSubLevel(entity.level(), position);

        return instance.clampToBounds(
                globalPos.x * multiplier,
                globalPos.y,
                globalPos.z * multiplier
        );
    }

}