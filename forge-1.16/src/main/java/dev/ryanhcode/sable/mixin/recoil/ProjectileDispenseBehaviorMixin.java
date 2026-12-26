package dev.ryanhcode.sable.mixin.recoil;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.dispenser.ProjectileDispenseBehavior;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Give projectile behavior on dispensers recoil
 */
@Mixin(ProjectileDispenseBehavior.class)
public class ProjectileDispenseBehaviorMixin {


    @Inject(method = "execute", at = @At("TAIL"))
    private void sable$applyRecoil(final IBlockSource blockSource,
                                   final ItemStack itemStack,
                                   final CallbackInfoReturnable<ItemStack> cir,
                                   @Local final Vector3d position,
                                   @Local final Direction direction){
        final ServerWorld level = blockSource.getLevel();
        final SubLevel subLevel = Sable.HELPER.getContaining(level, position);

        if (subLevel instanceof ServerSubLevel) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            final org.joml.Vector3d impulse = new org.joml.Vector3d(direction.getStepX(), direction.getStepY(), direction.getStepZ())
                    .mul(-1.5);

            RigidBodyHandle.of(serverSubLevel)
                    .applyImpulseAtPoint(JOMLConversion.toJOML(position), impulse);
        }
    }
}