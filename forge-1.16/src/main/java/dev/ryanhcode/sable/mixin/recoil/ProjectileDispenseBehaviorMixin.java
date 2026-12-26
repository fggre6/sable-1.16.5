package dev.ryanhcode.sable.mixin.recoil;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.dispenser.IPosition;
import net.minecraft.dispenser.ProjectileDispenseBehavior;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Give projectile behavior on dispensers recoil
 */
@Mixin(ProjectileDispenseBehavior.class)
public class ProjectileDispenseBehaviorMixin {

    // 1.16.5 execute(IBlockSource, ItemStack) LVT (official mappings):
    //   slot 3 lvt_3_1_ World, slot 4 lvt_4_1_ IPosition, slot 5 lvt_5_1_ Direction,
    //   slot 6 lvt_6_1_ ProjectileEntity. Local names are compiler-generated, so
    //   match by unique type (IPosition / Direction) instead of a fragile name.
    @Inject(method = "execute", at = @At("TAIL"))
    private void sable$applyRecoil(final IBlockSource blockSource,
                                   final ItemStack itemStack,
                                   final CallbackInfoReturnable<ItemStack> cir,
                                   @Local final IPosition iposition,
                                   @Local final Direction direction) {
        final ServerWorld level = blockSource.getLevel();
        // 1.16.5 IPosition exposes x()/y()/z(); SableCompanion#getContaining expects MC Vector3d.
        final Vector3d position = new Vector3d(iposition.x(), iposition.y(), iposition.z());
        final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(level, position);

        if (subLevel instanceof ServerSubLevel) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
            final org.joml.Vector3d impulse = new org.joml.Vector3d(direction.getStepX(), direction.getStepY(), direction.getStepZ())
                    .mul(-1.5);

            final RigidBodyHandle handle = RigidBodyHandle.of(serverSubLevel);
            if (handle != null) {
                handle.applyImpulseAtPoint(JOMLConversion.toJOML(position), impulse);
            }
        }
    }
}
