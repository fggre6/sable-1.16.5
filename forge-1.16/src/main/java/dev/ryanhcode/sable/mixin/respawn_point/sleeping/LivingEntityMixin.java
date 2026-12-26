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
    @Overwrite(aliases = {"func_213370_a"})
    private void setPosToBed(final BlockPos blockPos) {
        // 1.16.5: JOMLConversion has no upFromBottomCenterOf; match vanilla setPosToBed offset
        final Vector3d coords = new Vector3d(blockPos.getX() + 0.5, blockPos.getY() + 0.6875, blockPos.getZ() + 0.5);
        final net.minecraft.util.math.vector.Vector3d projected = JOMLConversion.toMojang(Sable.HELPER.projectOutOfSubLevel(this.level, coords));
        this.setPos(projected.x, projected.y, projected.z);
    }

    @Redirect(method = {"stopSleeping", "lambda$stopSleeping$11"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;setPos(DDD)V"), expect = 1, require = 1)
    private void sable$stopSleeping(final LivingEntity instance, final double x, final double y, final double z) {
        final double halfHeight = this.getBoundingBox().getYsize() / 2.0;

        final Vector3d coords = new Vector3d(x, y + halfHeight, z);
        // 1.16.5 SableCompanion.projectOutOfSubLevel is pure (->new); capture the result
        // instead of discarding it, otherwise the out-of-sublevel projection is lost.
        final Vector3d projected = Sable.HELPER.projectOutOfSubLevel(this.level, coords, new Vector3d());
        projected.sub(0.0, halfHeight, 0.0);
        final net.minecraft.util.math.vector.Vector3d mojangCoords = JOMLConversion.toMojang(projected);
        instance.setPos(mojangCoords.x, mojangCoords.y, mojangCoords.z);
    }
}