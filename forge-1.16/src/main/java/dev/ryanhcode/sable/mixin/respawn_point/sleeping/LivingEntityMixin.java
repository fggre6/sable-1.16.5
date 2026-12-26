package dev.ryanhcode.sable.mixin.respawn_point.sleeping;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {

    public LivingEntityMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    /**
     * @author RyanH
     * @reason Sleeping on sub-levels
     */
    @Overwrite
    private void setPosToBed(final BlockPos blockPos) {
        final Vector3d coords = JOMLConversion.upFromBottomCenterOf(blockPos, 0.6875);
        final net.minecraft.util.math.vector.Vector3d projected = JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(this.level, coords));
        this.setPos(projected.x, projected.y, projected.z);
    }

    @SuppressWarnings("UnresolvedMixinReference")
    @Redirect(method = "lambda$stopSleeping$10", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;setPos(DDD)V"), expect = 1, require = 1)
    private void sable$stopSleeping(final LivingEntity instance, final double x, final double y, final double z) {
        final double halfHeight = this.getBoundingBox().getYsize() / 2.0;

        final Vector3d coords = new Vector3d(x, y + halfHeight, z);
        Sable.HELPER.projectOutOfSubLevel(this.level, coords).sub(0.0, halfHeight, 0.0);
        final net.minecraft.util.math.vector.Vector3d mojangCoords = JOMLConversion.toMojang(coords);
        instance.setPos(mojangCoords.x, mojangCoords.y, mojangCoords.z);
    }
}