package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.vertical_gearbox;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.gearbox.VerticalGearboxItem;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fixes vertical gearbox placement direction
 */
@Mixin(VerticalGearboxItem.class)
public class VerticalGearboxItemMixin {

    @Redirect(method = "updateCustomBlockEntityTag", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDirection()Lnet/minecraft/core/Direction;"))
    private Direction sable$getDirection(final Player player, @Local(argsOnly = true) final BlockPos pos, @Local(argsOnly = true) final World level) {
        final SubLevel subLevel = Sable.HELPER.getContaining(level, pos);

        if (subLevel != null) {
            SubLevelHelper.pushEntityLocal(subLevel, player);
            final Direction dir = player.getDirection();
            SubLevelHelper.popEntityLocal(subLevel, player);

            return dir;
        }

        return player.getDirection();
    }
}