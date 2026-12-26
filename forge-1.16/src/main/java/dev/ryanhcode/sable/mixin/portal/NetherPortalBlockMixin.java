package dev.ryanhcode.sable.mixin.portal;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
public abstract class NetherPortalBlockMixin {

    @Redirect(method = "findDimensionEntryPoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;clamp(DDD)D", ordinal = 0))
    private double sable$clampPortalX(final double value, final double min, final double max, @Local(argsOnly = true) final ServerWorld destination) {
        final Entity self = (Entity) (Object) this;
        final SableCompanion helper = Sable.HELPER;
        final org.joml.Vector3d globalPos = helper.projectOutOfSubLevel(
                self.level,
                new Vector3d(self.getX(), self.getY(), self.getZ())
        );
        final double multiplier = DimensionType.getTeleportationScale(self.level.dimensionType(), destination.dimensionType());

        return MathHelper.clamp(globalPos.x * multiplier, min, max);
    }

    @Redirect(method = "findDimensionEntryPoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;clamp(DDD)D", ordinal = 1))
    private double sable$clampPortalZ(final double value, final double min, final double max, @Local(argsOnly = true) final ServerWorld destination) {
        final Entity self = (Entity) (Object) this;
        final SableCompanion helper = Sable.HELPER;
        final org.joml.Vector3d globalPos = helper.projectOutOfSubLevel(
                self.level,
                new Vector3d(self.getX(), self.getY(), self.getZ())
        );
        final double multiplier = DimensionType.getTeleportationScale(self.level.dimensionType(), destination.dimensionType());

        return MathHelper.clamp(globalPos.z * multiplier, min, max);
    }

}
