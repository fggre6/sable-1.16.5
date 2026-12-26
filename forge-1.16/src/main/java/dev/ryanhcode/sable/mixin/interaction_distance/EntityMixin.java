package dev.ryanhcode.sable.mixin.interaction_distance;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Inject(method = "distanceTo(Lnet/minecraft/entity/Entity;)F", at = @At("HEAD"), cancellable = true)
    public void sable$distanceTo(final Entity entity, final CallbackInfoReturnable<Float> cir) {
        final Entity self = (Entity) (Object) this;
        final World level = self.level;
        final Vector3d pos = self.position();
        final double distanceSquared = Sable.HELPER.distanceSquaredWithSubLevels(level, JOMLConversion.toJOML(pos), JOMLConversion.toJOML(entity.position()));

        cir.setReturnValue((float) Math.sqrt(distanceSquared));
    }

    @Inject(method = "distanceToSqr(DDD)D", at = @At("HEAD"), cancellable = true)
    public void sable$distanceToSqrXYZ(final double x, final double y, final double z, final CallbackInfoReturnable<Double> cir) {
        final Entity self = (Entity) (Object) this;
        final World level = self.level;
        final Vector3d pos = self.position();

        cir.setReturnValue(Sable.HELPER.distanceSquaredWithSubLevels(level, JOMLConversion.toJOML(pos), new org.joml.Vector3d(x, y, z)));
    }

    @Inject(method = "distanceToSqr(Lnet/minecraft/util/math/vector/Vector3d;)D", at = @At("HEAD"), cancellable = true)
    public void sable$distanceToSqrVec(final Vector3d vec3, final CallbackInfoReturnable<Double> cir) {
        final Entity self = (Entity) (Object) this;
        final World level = self.level;
        final Vector3d pos = self.position();

        cir.setReturnValue(Sable.HELPER.distanceSquaredWithSubLevels(level, JOMLConversion.toJOML(pos), JOMLConversion.toJOML(vec3)));
    }

}
